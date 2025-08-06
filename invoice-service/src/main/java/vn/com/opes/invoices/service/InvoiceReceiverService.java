package vn.com.opes.invoices.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.policies.dto.kafka.KafkaPolicyInvoiceDto;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.costs.InvoiceTransactionType;
import vn.com.opes.invoices.dao.domain.*;
import vn.com.opes.invoices.dao.repos.*;
import vn.com.opes.invoices.dto.*;
import vn.com.opes.invoices.flow.steps.InvoiceReceiver;
import vn.com.opes.invoices.flow.steps.InvoiceTaskSubmitter;
import vn.com.opes.invoices.utils.NumberUtils;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import javax.transaction.Transactional;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;

@Slf4j
@Service
@AllArgsConstructor
public class InvoiceReceiverService implements InvoiceReceiver {
    private final PaymentBuyerRepo paymentBuyerRepo;
    private final InvoiceRequestRepo invoiceRequestRepo;
    private final InvoiceRequestAdjustmentRepo invoiceRequestAdjustmentRepo;
    private final InvoicePoliciesService policiesService;
    private final InvoiceTaskSubmitter invoiceTask01SubmitService;
    private final InvoiceRequestErrorRepo invoiceRequestErrorRepo;
    private final CacheInvoices cacheInvoices;
    private final ObjectMapper objectMapper;
    private final InvoicePoliciesService invoicePoliciesService;
    private final InvoiceCancellationRepo invoiceCancellationRepo;
    private final InvoiceQueryService invoiceQueryService;
    private final InvoiceV1ClientService invoiceV1ClientService;
    private final InvoiceCoreDetailRepo invoiceCoreDetailRepo;
    private final InvoiceRequestExportRepo invoiceRequestExportRepo;


    private OpesResponseDto<?> makeSureUniqueProcess(String code, Function<Void, OpesResponseDto<Boolean>> runner) {
        OpesResponseDto<?> result;
        if (cacheInvoices.lockUniqueOfResource(code, 1)) {
            result = runner.apply(null);
            cacheInvoices.releaseResourceKey(code);
        } else {
            result = new OpesResponseDto<>();
            result.setResponseConde(OpesStatusCode.BIND_ERROR);
            result.appendMessage("can not lock resource [" + code + "] because other processing is running on this.");
        }

        return result;
    }


    private StringBuilder validatePaymentBuyerInfo(KafkaPolicyInvoiceDto.InvoiceRequestDto invoiceReq) {
        StringBuilder sb = new StringBuilder();
        if (!StringUtils.hasText(invoiceReq.getInvoiceAddress())) {
            sb.append("address is not empty");
        }

        if (invoiceReq.getInvoiceIsCompany() != null && invoiceReq.getInvoiceIsCompany()) {
            if (!StringUtils.hasText(invoiceReq.getInvoiceTaxCode())) {
                sb.append("tax code is not empty");
            }

            var taxCodeLength = invoiceReq.getInvoiceTaxCode().getBytes().length;
            if (!(taxCodeLength == 10) && !(taxCodeLength == 14 && invoiceReq.getInvoiceTaxCode().contains("-"))) {
                sb.append("tax code invalid");
            }

            if (!StringUtils.hasText(invoiceReq.getInvoiceCompanyName())) {
                sb.append("company name is not empty");
            }
        }
        return sb;
    }

    public OpesResponseDto<?> customerRequestExport(String polNo, String goodCode, PaymentBuyerDto paymentInvoice) {
        if (StringUtils.hasText(polNo)){
            var checkResult = invoiceQueryService.getAllExportInvoice(polNo,false);
            if (checkResult.isSuccess() && checkResult.getContent() != null){
                return OpesResponseDto.of(OpesStatusCode.PERMISSION_DENIED, "export already!");
            }

            if (polNo.startsWith("PL-")){
                // for odin car in core!
                return invoiceV1ClientService.customerRequestExportInvoiceCore(polNo, paymentInvoice);
            }
            var isInvoiceV1 = policiesService.listPolicyDetailsByPolNo(polNo);
            if (isInvoiceV1.isSuccess() && isInvoiceV1.getContent() != null
                && isInvoiceV1.getContent()
                    .stream().anyMatch(e -> cacheInvoices.getProgByProgCode(e.getPolProgCode()) != null)){
                return OpesResponseDto.of(OpesStatusCode.PERMISSION_DENIED, "this will be auto export");
            }
            else{
                // for older
                return invoiceV1ClientService.customerRequestExportInvoiceLegacy(polNo, paymentInvoice);
            }

        }

        var responsePayment = policiesService.getPaymentOrderDetail(goodCode);
        if (responsePayment.isSuccess() && responsePayment.getContent() != null){
            var payment = responsePayment.getContent();
//            payment.getProgCode()
            return responsePayment;
        }
        return null;
    }

    @Override
    public OpesResponseDto<?> requestExport(KafkaPolicyInvoiceDto kafkaInvoiceReq) {
        try {
            var invoiceReq = kafkaInvoiceReq.getInvoice();
            if (!StringUtils.hasText(invoiceReq.getInvReqType())){
                invoiceReq.setInvReqType(InvoiceRequestType.INV_ORG.getValue());
            }

//            log.info("Export an invoice with goodCode {}, progCode {}, and paymentInvoice {}", goodCode, progCode, invoiceReq);
            var response = new OpesResponseDto<>();
            StringBuilder sb = validatePaymentBuyerInfo(invoiceReq);

            if (invoiceReq.getInvoiceIsCompany() == null || !invoiceReq.getInvoiceIsCompany()) {
                invoiceReq.setInvoiceIsCompany(false);
            }

            if (sb.length() > 10) {
                log.error("request error: {}", sb);
                response.setResponseConde(OpesStatusCode.BIND_ERROR);
                response.appendMessage(sb.toString());

                logExportingError(kafkaInvoiceReq.getGoodCode(), kafkaInvoiceReq.getProgCode(), kafkaInvoiceReq, "The length of information is less than 10 [" + sb.toString() + "]");
            }
            else if (!StringUtils.hasText(kafkaInvoiceReq.getGoodCode())){
                response.setResponseConde(OpesStatusCode.BIND_ERROR);
                response.appendMessage("goodCode is not empty!");

                logExportingError(kafkaInvoiceReq.getGoodCode(), kafkaInvoiceReq.getProgCode(), kafkaInvoiceReq, "goodCode is not empty!");
            }
            else if (!StringUtils.hasText(kafkaInvoiceReq.getProgCode())){
                response.setResponseConde(OpesStatusCode.BIND_ERROR);
                response.appendMessage("progCode is not empty!");

                logExportingError(kafkaInvoiceReq.getGoodCode(), kafkaInvoiceReq.getProgCode(), kafkaInvoiceReq, "progCode is not empty!");
            }
            else {
                var invoiceReqType = InvoiceRequestType.valueOf(invoiceReq.getInvReqType());
                var goodCode = kafkaInvoiceReq.getGoodCode();
                var result = makeSureUniqueProcess(goodCode, unused -> requestExportGoodCode(goodCode, invoiceReqType, kafkaInvoiceReq));
                response.setContent(List.of(result));
            }
            return response;
        } catch (Exception ex) {
            log.error("requestExport: {}",ex.getMessage(), ex);
            logExportingError(kafkaInvoiceReq.getGoodCode(), kafkaInvoiceReq.getProgCode(), kafkaInvoiceReq, "ex: message "+ex.getMessage());
            var response = new OpesResponseDto<Boolean>();
            response.setResponseConde(OpesStatusCode.BIND_ERROR);
            response.appendMessage(ex.getMessage());
//            invoiceTaskEmailSender.sendEmailAlertInvoice(isVerifyTime, response, polNo, goodCode, progCode, paymentInvoice);
            return response;
        }
    }

    private void logExportingError(String goodCode, String progCode, KafkaPolicyInvoiceDto invoiceReq, String reason){
        try {
            var reqError = new InvoiceRequestError();
            reqError.setInvoiceGoodCode(goodCode);
//        reqError.setPolNo(polNo);
            reqError.setLastUpdate(Instant.now());
            reqError.setProgCode(progCode);
            reqError.setError(reason);
            if (invoiceReq != null){
                reqError.setRequestBody(objectMapper.writeValueAsString(invoiceReq));
            }
            invoiceRequestErrorRepo.save(reqError);
        }
        catch (Exception ex){
            log.error(ex.getMessage(),ex);
        }
        finally {
            invoicePoliciesService.markExportInvoiceError(goodCode, null, reason);
        }
    }

    private void logExportingInvoiceCoreError(String goodCode, String progCode, InvoiceCoreExportDto invoiceReq, String reason){
        try {
            var reqError = new InvoiceRequestError();
            reqError.setInvoiceGoodCode(goodCode);
//        reqError.setPolNo(polNo);
            reqError.setLastUpdate(Instant.now());
            reqError.setProgCode(progCode);
            reqError.setError(reason);
            if (invoiceReq != null){
                reqError.setRequestBody(objectMapper.writeValueAsString(invoiceReq));
            }
            invoiceRequestErrorRepo.save(reqError);
        }
        catch (Exception ex){
            log.error(ex.getMessage(),ex);
        }
        finally {
            invoicePoliciesService.markExportInvoiceError(goodCode, null, reason);
        }
    }


    public InvoiceRequest newInvoiceRequest(String goodCode, String progCode, String executionType) {
        var request = new InvoiceRequest(goodCode, progCode, executionType);
//        request.setAccessCode(RandomStringUtils.random(10, true, true).toUpperCase());
        request.setAccessCode(NumberUtils.uniqueKey());
        request.setExporter("VNPT");
        request.setExecutionCounter(0L);
        request.setInvoiceHashKey("0:"+request.getAccessCode());
        request.setInvoiceExportDate(Instant.now());
        return request;
    }

    private OpesResponseDto<Boolean> requestExportGoodCode(String goodCode, InvoiceRequestType invoiceRequestType, KafkaPolicyInvoiceDto kafkaInvoiceMessage) {
        var response = new OpesResponseDto<Boolean>();

        var check = invoiceRequestRepo.findOneByInvoiceGoodCode(goodCode);
        if (check.isEmpty()) {
            var executionType = StringUtils.hasText(kafkaInvoiceMessage.getInvoice().getExecutionType())
                    ? kafkaInvoiceMessage.getInvoice().getExecutionType()
                    : KafkaPolicyInvoiceDto.ExecutionTypeRealtime;

            var polChangeId = kafkaInvoiceMessage.getInvoice().getPolicyChangedId();

            var buyer = new PaymentBuyerDto(kafkaInvoiceMessage.getInvoice());

            var id = saveRequest(
                    goodCode,
                    kafkaInvoiceMessage.getProgCode(),
                    buyer,
                    invoiceRequestType,
                    executionType,
                    kafkaInvoiceMessage.getPolNo(),
                    polChangeId,
                    false,
                    kafkaInvoiceMessage.getInvoice().getPolActivateDate(),
                    kafkaInvoiceMessage.getInvoice().getPolEndorseNumber(),
                    kafkaInvoiceMessage.getEx1(),
                    kafkaInvoiceMessage.getEx2(),
                    kafkaInvoiceMessage.getEx3(),
                    kafkaInvoiceMessage.getEx4(),
                    kafkaInvoiceMessage.getEx5()
            );

            if (id > 0){
                if (StringUtils.hasText(goodCode)) {
                    kafkaInvoiceMessage.getInvoice().setInvoiceGoodCode(goodCode);
                }
                paymentBuyerRepo.saveAndFlush(new PaymentBuyer(buyer, id));
                if (StringUtils.hasText(kafkaInvoiceMessage.getInvoice().getTerminateReason())) {
                    insertInvoiceTerminationReason(id, kafkaInvoiceMessage.getInvoice().getTerminateReason());
                }

                return invoiceTask01SubmitService.submitInvoiceToExport(id, false);
            }
            else{
                response.setResponseConde(OpesStatusCode.ARGUMENT_NOT_VALID);
                response.setContent(false);
            }

        }
        else {
            response.setContent(true);
            response.setMessage("exiting invoice with goodCode: "+goodCode);
        }


        return response;
    }


    @Transactional
    private Long saveRequest(String goodCode,
                             String progCode,
                             PaymentBuyerDto buyer,
                             InvoiceRequestType invoiceRequestType,
                             String executionType,
                             String adjustFromPolNo,
                             Long polChangeId,
                             boolean isIdit,
                             Instant polActiveDate,
                             String polEndorseNumber,
                             String ex1,
                             String ex2,
                             String ex3,
                             String ex4,
                             String ex5) {
        var invoiceRequest = newInvoiceRequest(goodCode, progCode, executionType);
        invoiceRequest.setInvReqType(invoiceRequestType.getValue());
        invoiceRequest.setInvoiceTransaction(invoiceRequestType.getTransaction());
        invoiceRequest.setPolActiveDate(polActiveDate);
        invoiceRequest.setEx1(ex1);
        invoiceRequest.setEx2(ex2);
        invoiceRequest.setEx3(ex3);
        invoiceRequest.setEx4(ex4);
        invoiceRequest.setEx5(ex5);

        InvoiceRequestAdjustment requestAdjustment = null;

        if (!InvoiceTransactionType.isExport(invoiceRequestType.getTransaction())){
            if (!StringUtils.hasText(adjustFromPolNo)){
                invoiceRequest.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                logExportingError(goodCode,progCode,null, "could not get invoice because adjustFromPolNo is empty!");
                return -1L;
            }
            if (polChangeId == null || polChangeId <= 1){
                invoiceRequest.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                logExportingError(goodCode,progCode,null, "could not get invoice because polChangeId is null or empty");
                return -1L;
            }

            var result = invoiceQueryService.getOriginExportInvoice(adjustFromPolNo);
            if (result == null || result.getContent() == null || result.getContent().isEmpty() || result.getContent().size() > 1){
                invoiceRequest.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                logExportingError(goodCode,progCode,null, "could not get invoice access code correctly!");
                return -1L;
            }

            var originalInvoice = result.getContent().get(0);
            if (originalInvoice.isCancelled()){
                invoiceRequest.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                logExportingError(goodCode,progCode,null, "the root invoice with request_id: ["+originalInvoice.getId()+"] cancelled already!");
                return -1L;
            }

            boolean hasBuyerInfoChanged = true;
            var originBuyer = paymentBuyerRepo.findOneByRequestId(originalInvoice.getId());
            if (originBuyer.getInvoiceBuyerName().equalsIgnoreCase(buyer.getInvoiceBuyerName())
                    && originBuyer.getInvoiceAddress().equalsIgnoreCase(buyer.getInvoiceAddress())) {
                hasBuyerInfoChanged = false;
            }
            if (InvoiceRequestType.ADJ_UNCHANGED_FEE == invoiceRequestType){
                if (!hasBuyerInfoChanged) {
                    invoiceRequest.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                    logExportingError(goodCode,progCode,null, "ADJ_UNCHANGED_FEE but there are nothing change to invoice!");
                    return -1L;
                }
            }

            if (!StringUtils.hasText(buyer.getInvoiceTaxCode()) && StringUtils.hasText(originBuyer.getInvoiceTaxCode())){
                buyer.setInvoiceTaxCode(originBuyer.getInvoiceTaxCode());
            }
            else if (StringUtils.hasText(buyer.getInvoiceTaxCode())
                    && StringUtils.hasText(originBuyer.getInvoiceTaxCode())
                    && !originBuyer.getInvoiceTaxCode().equalsIgnoreCase(buyer.getInvoiceTaxCode())){
                invoiceRequest.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                logExportingError(goodCode,progCode,null, "TaxCode is not same origin taxCode:" +originBuyer.getInvoiceTaxCode() + " adjust taxCode: "+buyer.getInvoiceTaxCode());
                return -1L;
            }

            invoiceRequest.setAdjustedInvKey(originalInvoice.getAccessCode());
            requestAdjustment = new InvoiceRequestAdjustment();
            requestAdjustment.setPolNo(adjustFromPolNo);
            requestAdjustment.setHasBuyerChange(hasBuyerInfoChanged);
            requestAdjustment.setProgCode(progCode);
            requestAdjustment.setExportRequestId(originalInvoice.getId());
            requestAdjustment.setExportInvoiceNo(originalInvoice.getInvoiceNo());
            requestAdjustment.setExportAccessCode(originalInvoice.getAccessCode());
            requestAdjustment.setExportGoodCode(originalInvoice.getInvoiceGoodCode());
            requestAdjustment.setAdjustInvReqType(invoiceRequest.getInvReqType());
            requestAdjustment.setAdjustPolChangedId(polChangeId);
            requestAdjustment.setAdjustMinutesFile(invoiceRequestType.getFileAdjustPrefix()+invoiceRequest.getAccessCode()+".pdf");
            requestAdjustment.setAdjustPolEndorsementNo(polEndorseNumber);
        }

        invoiceRequest.setInvoiceTaxCode(buyer.getInvoiceTaxCode());
        invoiceRequest.setIsIdit(isIdit);
        // Bổ sung mapping 5 trường ex1-ex5 từ message vào entity trước khi lưu DB
        invoiceRequest.setEx1(ex1);
        invoiceRequest.setEx2(ex2);
        invoiceRequest.setEx3(ex3);
        invoiceRequest.setEx4(ex4);
        invoiceRequest.setEx5(ex5);
        var saveRequest = invoiceRequestRepo.saveAndFlush(invoiceRequest);


        if (requestAdjustment != null){
            requestAdjustment.setAdjustRequestId(saveRequest.getId());
            requestAdjustment.setAdjustGoodCode(saveRequest.getInvoiceGoodCode());
            requestAdjustment.setAdjustAccessCode(saveRequest.getAccessCode());

            invoiceRequestAdjustmentRepo.save(requestAdjustment);
        }


        return saveRequest.getId();
    }


    public InvoiceRequestAdjustment createRequestAdjustment(InvoiceRequest originRequest,
                                                            InvoiceRequestType invoiceRequestType,
                                                            String adjustFromPolNo,
                                                            InvoiceRequest saveRequest,
                                                            Long polChangeId,
                                                            String polEndorseNumber){
        var requestAdjustment = new InvoiceRequestAdjustment();
        requestAdjustment.setPolNo(adjustFromPolNo);
        requestAdjustment.setProgCode(originRequest.getProgCode());
        requestAdjustment.setExportRequestId(originRequest.getId());
        requestAdjustment.setExportInvoiceNo(originRequest.getInvoiceNo());
        requestAdjustment.setExportAccessCode(originRequest.getAccessCode());
        requestAdjustment.setExportGoodCode(originRequest.getInvoiceGoodCode());
        requestAdjustment.setAdjustInvReqType(invoiceRequestType.getValue());
        requestAdjustment.setAdjustPolChangedId(polChangeId);
        requestAdjustment.setAdjustMinutesFile(invoiceRequestType.getFileAdjustPrefix()+saveRequest.getAccessCode()+".pdf");

        requestAdjustment.setAdjustRequestId(saveRequest.getId());
        requestAdjustment.setAdjustGoodCode(saveRequest.getInvoiceGoodCode());
        requestAdjustment.setAdjustAccessCode(saveRequest.getAccessCode());
        requestAdjustment.setAdjustPolEndorsementNo(polEndorseNumber);

        return requestAdjustment;
    }

    public void insertInvoiceTerminationReason(Long requestId, String message) {
        InvoiceCancellation invoiceCancellation = invoiceCancellationRepo.findFirstByRequestId(requestId).orElse(new InvoiceCancellation());
        if (invoiceCancellation.getRequestId() == null) {
            invoiceCancellation.setRequestId(requestId);
        }
        invoiceCancellation.setTerminateCode(message);

        invoiceCancellationRepo.save(invoiceCancellation);
    }



//    @Deprecated
//    private OpesResponseDto<Boolean> requestExportWithInstallmentPayment(String polNo, KafkaPolicyInvoiceDto.InvoiceRequestDto paymentBuyer, List<InvoiceExportDto> extractedData) {
//        var response = new OpesResponseDto();
//
//        var results = extractedData.stream().map(paymentItem -> {
//            var itemResponse = new OpesResponseDto();
//
//            //check payment goodCode is exported or not;
//            var check = paymentDetailRepo.findAllByInvoiceGoodCode(paymentItem.getGoodCode());
//            if (!check.isEmpty()) {
//                itemResponse.setErrorCode(OpesStatusCode.BIND_ERROR);
//                itemResponse.setMessage(String.format("GoodCode %s has been export", paymentItem.getGoodCode()));
//                return itemResponse;
//            }
//
//            var canExport = invoiceSupporterService.checkPaymentCanBeExportInvoice(paymentItem, null);
//            if (!canExport) {
//                itemResponse.setErrorCode(OpesStatusCode.BIND_ERROR);
//                itemResponse.setMessage(String.format("GoodCode %s can not export", paymentItem.getGoodCode()));
//                return itemResponse;
//            }
//
//
//            //Lấy progCode đầu tiên từ danh sách sản phẩm trong payment
//            var paymentDetail = paymentItem.getDetails().stream().filter(it -> it.getProgCode() != null).findFirst();
//
//            if (paymentDetail.isEmpty()) {
//                itemResponse.setErrorCode(OpesStatusCode.BIND_ERROR);
//                itemResponse.setMessage(String.format("Can not find any progCode in payment with goodCode %s", paymentItem.getGoodCode()));
//                return itemResponse;
//            }
//
//            var executionType = StringUtils.hasText(paymentBuyer.getExecutionType())
//                    ? paymentBuyer.getExecutionType()
//                    : KafkaPolicyInvoiceDto.ExecutionTypeRealtime;
//
//            //TODO handle export
//            var id = saveRequest( paymentItem.getGoodCode(), paymentDetail.get().getProgCode(), executionType, paymentBuyer);
//            return invoiceTaskSubmitService.submitInvoiceForInstallmentPayment(id, false);
//        });
//
//
//        response.setContent(results.collect(Collectors.toList()));
//        return response;
//    }

    public OpesResponseDto<?> requestExportInvoiceCore(InvoiceCoreExportDto invoiceCoreExportDto) {
        try {
            var buyerInfo = invoiceCoreExportDto.getContactInfo();
            var invoiceReq = new KafkaPolicyInvoiceDto.InvoiceRequestDto();
            invoiceReq.setInvReqType(InvoiceRequestType.INV_ORG.getValue());
            invoiceReq.setInvoiceIsCompany(buyerInfo.getIsLegalEntity());
            var response = new OpesResponseDto<>();
            StringBuilder sb = validatePaymentBuyerInfo(buyerInfo);

            if (sb.length() > 10) {
                log.error("request error: {}", sb);
                response.setResponseConde(OpesStatusCode.BIND_ERROR);
                response.appendMessage(sb.toString());

                logExportingInvoiceCoreError(invoiceCoreExportDto.getConsolidatedInstallmentId(), invoiceCoreExportDto.getProgCode(), invoiceCoreExportDto, "The length of information is less than 10 [" + sb.toString() + "]");
            }
            else if (!StringUtils.hasText(invoiceCoreExportDto.getConsolidatedInstallmentId())){
                response.setResponseConde(OpesStatusCode.BIND_ERROR);
                response.appendMessage("goodCode is not empty!");

                logExportingInvoiceCoreError(invoiceCoreExportDto.getConsolidatedInstallmentId(), invoiceCoreExportDto.getProgCode(), invoiceCoreExportDto, "goodCode is not empty!");
            }
            else if (!StringUtils.hasText(invoiceCoreExportDto.getProgCode())){
                response.setResponseConde(OpesStatusCode.BIND_ERROR);
                response.appendMessage("progCode is not empty!");

                logExportingInvoiceCoreError(invoiceCoreExportDto.getConsolidatedInstallmentId(), invoiceCoreExportDto.getProgCode(), invoiceCoreExportDto, "progCode is not empty!");
            }
            else {
                var invoiceReqType = InvoiceRequestType.valueOf(invoiceReq.getInvReqType());
                var goodCode = invoiceCoreExportDto.getConsolidatedInstallmentId();
                var result = makeSureUniqueProcess(goodCode, unused -> requestExportInvoiceCore(goodCode, invoiceReqType, invoiceCoreExportDto));
                response.setContent(List.of(result));
            }
            return response;
        } catch (Exception ex) {
            log.error("requestExport: {}",ex.getMessage(), ex);
            logExportingInvoiceCoreError(invoiceCoreExportDto.getConsolidatedInstallmentId(), invoiceCoreExportDto.getProgCode(), invoiceCoreExportDto, "ex: message "+ex.getMessage());
            var response = new OpesResponseDto<Boolean>();
            response.setResponseConde(OpesStatusCode.BIND_ERROR);
            response.appendMessage(ex.getMessage());
            return response;
        }
    }

    private StringBuilder validatePaymentBuyerInfo(InvoiceCoreExportDto.BuyerInfo buyerInfo) {
        StringBuilder sb = new StringBuilder();
        if (!StringUtils.hasText(buyerInfo.getAddress())) {
            sb.append("address is not empty");
        }

        if (buyerInfo.getIsLegalEntity() != null && buyerInfo.getIsLegalEntity()) {
            if (!StringUtils.hasText(buyerInfo.getCompanyTaxCode())) {
                sb.append("tax code is not empty");
            }

            var taxCodeLength = buyerInfo.getCompanyTaxCode().getBytes().length;
            if (!(taxCodeLength == 10) && !(taxCodeLength == 14 && buyerInfo.getCompanyTaxCode().contains("-"))) {
                sb.append("tax code invalid");
            }

            if (!StringUtils.hasText(buyerInfo.getCompanyName())) {
                sb.append("company name is not empty");
            }
        }
        return sb;
    }

    private OpesResponseDto<Boolean> requestExportInvoiceCore(String goodCode, InvoiceRequestType invoiceRequestType, InvoiceCoreExportDto invoiceCoreExportDto) {
        var response = new OpesResponseDto<Boolean>();
        var check = invoiceRequestRepo.findOneByInvoiceGoodCode(goodCode);
        if (check.isEmpty()) {
            var executionType =  KafkaPolicyInvoiceDto.ExecutionTypeRealtime;
            var invoice = covertRequestInvoiceCore(invoiceCoreExportDto);
            if(invoice == null) return OpesResponseDto.of(Boolean.FALSE);
            var buyer = new PaymentBuyerDto(invoice);
            var pol = invoiceCoreExportDto.getInstallments().get(0).getAssociatedPolicy().getPolNo().split("/")[0];
            var invoiceRequestExport = invoiceRequestExportRepo.findOneByPolNo(pol + "/00/00");
            String adjustFromPolNo = null;
            if(invoiceRequestExport.isPresent()){
                adjustFromPolNo = invoiceRequestExport.map(InvoiceRequestExport::getPolNo).orElse(null);
                invoiceRequestType = InvoiceRequestType.valueOf(InvoiceRequestType.ADJ_INCR_FEE.getValue());
            }

            var id = saveRequest(
                    goodCode,
                    invoiceCoreExportDto.getProgCode(),
                    buyer,
                    invoiceRequestType,
                    executionType,
                    adjustFromPolNo,
                    2L,
                    true,
                    null,
                    null,
                    invoiceCoreExportDto.getEx1(),
                    invoiceCoreExportDto.getEx2(),
                    invoiceCoreExportDto.getEx3(),
                    invoiceCoreExportDto.getEx4(),
                    invoiceCoreExportDto.getEx5()
            );

            if (id > 0){
                paymentBuyerRepo.saveAndFlush(new PaymentBuyer(buyer, id));
                InvoiceCoreDetail invoiceCoreDetail = new InvoiceCoreDetail();
                invoiceCoreDetail.setRequestId(id);
                invoiceCoreDetail.setData(invoiceCoreExportDto);
                invoiceCoreDetailRepo.saveAndFlush(invoiceCoreDetail);
                return invoiceTask01SubmitService.submitInvoiceToExport(id, false);
            }
            else{
                response.setResponseConde(OpesStatusCode.ARGUMENT_NOT_VALID);
                response.setContent(false);
            }

        }
        else {
            response.setContent(true);
            response.setMessage("exiting invoice with goodCode: "+goodCode);
        }


        return response;
    }

    private KafkaPolicyInvoiceDto.InvoiceRequestDto covertRequestInvoiceCore(InvoiceCoreExportDto invoiceCoreExportDto) {
        var invoice = new KafkaPolicyInvoiceDto.InvoiceRequestDto();
        try {
            InvoiceCoreExportDto.BuyerInfo buyerInfo = invoiceCoreExportDto.getContactInfo();
            List<InvoiceCoreExportDto.Installment> installments = invoiceCoreExportDto.getInstallments();
            invoice.setInvoiceBuyerName(buyerInfo.getBuyerName());
            invoice.setInvoiceAddress(buyerInfo.getAddress());
            invoice.setInvoiceIsCompany(buyerInfo.getIsLegalEntity());
            if(buyerInfo.getIsLegalEntity()) {
                invoice.setInvoiceCompanyName(buyerInfo.getCompanyName());
                invoice.setInvoiceTaxCode(buyerInfo.getCompanyTaxCode());
            }
            invoice.setInvoicePhone(buyerInfo.getPhone());
            invoice.setInvoiceGoodCode(invoiceCoreExportDto.getConsolidatedInstallmentId());
            invoice.setInvoiceEmail(buyerInfo.getEmail());
            invoice.setInvReqType(InvoiceRequestType.INV_ORG.getValue());
            Double feeVat = 0D;
            Double fee = 0D;
            for (InvoiceCoreExportDto.Installment installment : installments) {
                var mapItems = new HashMap<String, List<InvoiceCoreExportDto.Coverage>>();
                List<InvoiceCoreExportDto.Coverage> coverages = installment.getAssociatedPolicy().getCoverages();
                coverages.forEach(e -> {
                    mapItems.computeIfAbsent(e.getExportInvoiceName() + e.getInvoiceVatRate(), k -> new ArrayList<>()).add(e);
                });
                for (Map.Entry<String, List<InvoiceCoreExportDto.Coverage>> entry : mapItems.entrySet()) {
                    var v = entry.getValue();
                    for (InvoiceCoreExportDto.Coverage f : v) {
                        feeVat += f.getInstallmentCovGrossPremium();
                        fee += f.getInstallmentCovNetPremium();
                    }
                }

            }
            invoice.setInvoiceFee(fee.longValue());
            invoice.setInvoiceFeeVat(feeVat.longValue());
        }catch (Exception e){
            log.error("convert invoice Core error: " + invoiceCoreExportDto.getConsolidatedInstallmentId()+" " + e.getMessage());
            return null;
        }
        return  invoice;
    }
}







