package vn.com.opes.invoices.service;


import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.invoices.cache.CacheConfig;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.costs.InvoiceTransactionType;
import vn.com.opes.invoices.dao.domain.*;
import vn.com.opes.invoices.dao.repos.*;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.dto.InvoiceCoreExportDto;
import vn.com.opes.invoices.dto.PaymentDetailDto;
import vn.com.opes.invoices.dto.VnptInvInvoiceDto;
import vn.com.opes.invoices.flow.steps.InvoiceTaskSubmitter;
import vn.com.opes.invoices.service.vendors.impl.VendorInvoiceService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;


@Slf4j
@Service
public class InvoiceTask01SubmitService implements InvoiceTaskSubmitter {
    @Autowired
    private InvoicePoliciesService policiesService;

    @Autowired
    private VendorInvoiceService vendorInvoiceService;

    @Autowired
    private InvoiceRequestRepo invoiceRequestRepo;

    @Autowired
    private CacheInvoices cacheInvoices;

    @Autowired
    private CacheConfig cacheConfig;

    @Autowired
    private PaymentBuyerRepo paymentBuyerRepo;

    @Autowired
    private InvoiceSupporterService invoiceSupporterService;

    @Autowired
    private InvoiceRequestExportRepo invoiceRequestExportRepo;

    @Autowired
    private InvoiceRequestAdjustmentRepo invoiceRequestAdjustmentRepo;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InvoiceRequestErrorRepo invoiceRequestErrorRepo;

    @Autowired
    private VnptInvInvoiceRepo vnptInvInvoiceRepo;

    @SneakyThrows
    private void logExportingError(InvoiceRequest request, String reason) {
        var fakeGoodCode = request.getInvoiceGoodCode() + request.getId();
        var reqError = invoiceRequestErrorRepo.findByGoodCodeOrPolNo(fakeGoodCode).orElse(new InvoiceRequestError());
        reqError.setInvoiceGoodCode(fakeGoodCode);
        reqError.setLastUpdate(Instant.now());
        reqError.setProgCode(request.getProgCode());
        reqError.setError(reason);
        reqError.setRequestBody("requestId:" + request.getId());
        invoiceRequestErrorRepo.save(reqError);
        policiesService.markExportInvoiceError(request.getInvoiceGoodCode(), reqError.getError());
        invoiceRequestRepo.saveAndFlush(request);
    }

    private Optional<InvoiceRequest> checkOriginInvoiceForAdjustment(InvoiceRequest request, InvoiceRequestAdjustment adjustment, OpesResponseDto<Boolean> response) {
        var originCheck = invoiceRequestExportRepo.findOneByPolNo(adjustment.getPolNo());
        if (originCheck.isEmpty()) {
            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
            request.setExporterMessage("invoiceRequestExportRepo.findOneByPolNo(adjustment.getPolNo()) == null");
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.addMessage(request.getExporterMessage());
            logExportingError(request, request.getExporterMessage());
        } else if (originCheck.get().getIsCancelled()) {
            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
            request.setExporterMessage("the origin invoice has cancelled already!");
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.addMessage(request.getExporterMessage());
            logExportingError(request, request.getExporterMessage());
        } else {
            var originInvoice = invoiceRequestRepo.findById(originCheck.get().getRequestId()).orElse(null);
            if (originInvoice == null) {
                request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                request.setExporterMessage("the origin invoice is not found" + originCheck.get().getRequestId());
                response.setErrorCode(OpesStatusCode.BIND_ERROR);
                response.addMessage(request.getExporterMessage());
                logExportingError(request, request.getExporterMessage());
            } else if (!InvoiceRequestStatus.successExportedInvoice(originInvoice.getStatus())) {
                request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                request.setExporterMessage("the origin invoice has not exported");
                response.setErrorCode(OpesStatusCode.BIND_ERROR);
                response.addMessage(request.getExporterMessage());
                logExportingError(request, request.getExporterMessage());
            } else {
                return Optional.of(originInvoice);
            }
        }

        return Optional.empty();
    }

    public boolean isCompileGoodCode(String goodCode) {
        return Optional.ofNullable(goodCode).map(gc -> gc.startsWith("POL@")).orElse(false);
    }


    private List<InvoiceRequestExport> saveRequestExportInvoiceTransaction(InvoiceRequest request, List<PaymentDetailDto> paymentDetailList, VnptInvInvoiceDto vInvoice, OpesResponseDto<Boolean> response) {
        var listExport = new LinkedHashMap<String, InvoiceRequestExport>();
        var listExiting = new ArrayList<InvoiceRequestExport>();

        // binding - creating and checking
        for (var paymentDetail : paymentDetailList) {
            var export = new InvoiceRequestExport();
            export.setRequestId(request.getId());
            export.setPolNo(paymentDetail.getPolNo());
            export.setInvoiceGoodCode(paymentDetail.getInvoiceGoodCode());
            export.setProgCode(paymentDetail.getProgCode());
            export.setTotalBeforeVat(0L);
            export.setTotalAfterVat(0L);
            if (!StringUtils.hasText(export.getInvoiceGoodCode())) {
                export.setInvoiceGoodCode(request.getInvoiceGoodCode());
            }
            if (!StringUtils.hasText(export.getProgCode())) {
                export.setProgCode(request.getProgCode());
            }

            if (StringUtils.hasText(export.getPolNo())
                    && StringUtils.hasText(export.getInvoiceGoodCode())) {
                if (!export.getPolNo().equalsIgnoreCase("NA")) {
                    var check = invoiceRequestExportRepo.countByPolNo(export.getPolNo());
                    if (check != null && check <= 0) {
                        listExport.put(export.getPolNo(), export);
                    } else {
                        listExiting.add(export);
                    }
                } else {
                    listExiting.add(export);
                }
            }
        }

        // verify result
        if (!listExiting.isEmpty()) {
            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
            request.setExporterMessage("could not export because exiting policy numbers: " +
                    listExiting.stream().map(InvoiceRequestExport::getPolNo)
                            .collect(Collectors.joining(",")));
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.addMessage(request.getExporterMessage());
            logExportingError(request, request.getExporterMessage());
            return List.of();
        }

        // compile total before and after vat
        vInvoice.getProductList().forEach(e -> {
            var check = listExport.get(e.getExtra1());
            if (check != null) {
                check.setTotalAfterVat(check.getTotalAfterVat() + e.getAmount());
                check.setTotalBeforeVat(check.getTotalBeforeVat() + e.getTotal());
            }
        });

        return new ArrayList<>(listExport.values());

    }

    @Autowired
    private InvoiceCoreDetailRepo invoiceCoreDetailRepo;

    private OpesResponseDto<Boolean> extractInvoiceDataFromCoreToSubmit(InvoiceRequest request) {
        var response = new OpesResponseDto<Boolean>();
        response.setContent(false);
        InvoiceRequestAdjustment adjustment = null;
        if (!InvoiceTransactionType.isExport(request.getInvoiceTransaction())) {
            var check = invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(request.getId());
            if (check.isEmpty()) {
                request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                request.setExporterMessage("invoiceRequestAdjustmentRepo.findOneByAdjustRequestId == null");
                response.setErrorCode(OpesStatusCode.BIND_ERROR);
                response.addMessage(request.getExporterMessage());
                logExportingError(request, request.getExporterMessage());
                return response;
            }
            adjustment = check.get();
        }
        var buyer = paymentBuyerRepo.findOneByRequestId(request.getId());
        if (buyer == null) {
            response.setContent(false);
            response.setResponseConde(OpesStatusCode.BIND_ERROR);
            response.appendMessage("could not find buyer info of requestId: " + request.getId());
            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
            request.setExporterMessage("could not find buyer info of requestId: " + request.getId());
            logExportingError(request, request.getExporterMessage());
            return response;
        }
        var invoiceCoreDetail = invoiceCoreDetailRepo.findOneByRequestId(request.getId());
        var invoice = objectMapper.convertValue(invoiceCoreDetail.getData(), InvoiceCoreExportDto.class);
        var extractResponse = vendorInvoiceService.saveExtractInvoiceDataFromCore(request, buyer, invoice);
        if (!extractResponse.isSuccess() || extractResponse.getContent() == null) {
            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
            request.setExporterMessage(extractResponse.getMessage());
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.addMessage(request.getExporterMessage());
            logExportingError(request, request.getExporterMessage());
        } else {
            var listPaymentDetail = extractResponse.getContent().getFirst();
            var vInvoice = extractResponse.getContent().getSecond();

            // make sure to update request with total amount.
            request.setTotalBeforeVat(vInvoice.getTotal());
            request.setTotalAfterVat(vInvoice.getAmount());

            if (InvoiceTransactionType.isExport(request.getInvoiceTransaction())) {
                if (listPaymentDetail.stream().anyMatch(e ->
                        (!StringUtils.hasText(e.getPolNo()) || e.getPolNo().equalsIgnoreCase("NA")))) {
                    request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                    request.setExporterMessage("some payment with policy number is null or empty");
                    response.setErrorCode(OpesStatusCode.BIND_ERROR);
                    response.addMessage(request.getExporterMessage());
                    logExportingError(request, request.getExporterMessage());
                }
                var listExport = saveRequestExportInvoiceTransaction(request, listPaymentDetail, vInvoice, response);
                if (listExport.isEmpty()) {
                    request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                } else {
                    // fine it is ok to export!
                    invoiceRequestExportRepo.saveAll(listExport);
                    // THIS IS SUCCESS
                    response.setContent(true);
                    request.setExporterMessage("");
                    request.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
                }
            } else {
                var checkResult = checkOriginInvoiceForAdjustment(request, adjustment, response);
                if (checkResult.isPresent()) {
                    // THIS IS SUCCESS
                    response.setContent(true);
                    request.setExporterMessage("");
                    request.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
                }
            }
            if (InvoiceRequestStatus.READY_TO_SUBMIT.equals(request.getStatus())
                    && !InvoiceTransactionType.isExport(request.getInvoiceTransaction())
                    && adjustment != null) {
                adjustment.setTotalAfterVat(request.getTotalAfterVat());
                adjustment.setTotalBeforeVat(request.getTotalBeforeVat());
                if (StringUtils.hasText(adjustment.getAdjustMinutesFile())) {
                    adjustment.setAdjustMinutesFile("INV" + request.getAccessCode() + ".pdf");
                }

                invoiceRequestAdjustmentRepo.save(adjustment);
            }

            invoiceRequestRepo.saveAndFlush(request);
        }
        return response;
    }

    private OpesResponseDto<Boolean> extractInvoiceDataToSubmit(InvoiceRequest request, boolean isInstallment) {
        var response = new OpesResponseDto<Boolean>();
        response.setContent(false);
        Long changeId = null;
        String polNo = null;
        InvoiceRequestAdjustment adjustment = null;

        if (!InvoiceTransactionType.isExport(request.getInvoiceTransaction())) {
            var check = invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(request.getId());
            if (check.isEmpty()) {
                request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                request.setExporterMessage("invoiceRequestAdjustmentRepo.findOneByAdjustRequestId == null");
                response.setErrorCode(OpesStatusCode.BIND_ERROR);
                response.addMessage(request.getExporterMessage());
                logExportingError(request, request.getExporterMessage());
                return response;
            }
            adjustment = check.get();
            changeId = adjustment.getAdjustPolChangedId();
        }

        if (isCompileGoodCode(request.getInvoiceGoodCode())) {
            var temp = request.getInvoiceGoodCode().split("@");
            polNo = temp[1];
        }

        var result = policiesService.extractInvoiceRequest(
                request.getInvoiceGoodCode(),
                polNo,
                request.getInvReqType(),
                changeId
        );

        if (result.isSuccess()) {
            var buyer = paymentBuyerRepo.findOneByRequestId(request.getId());
            if (buyer == null) {
                response.setContent(false);
                response.setResponseConde(OpesStatusCode.BIND_ERROR);
                response.appendMessage("could not find buyer info of requestId: " + request.getId());
                request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                request.setExporterMessage("could not find buyer info of requestId: " + request.getId());
                logExportingError(request, request.getExporterMessage());
                return response;
            }
            var invoice = result.getContent().get(0);
            if (!StringUtils.hasText(request.getGovInvoiceCode())) {
                request.setInvoiceGoodCode(buyer.getInvoiceGoodCode());
            }

            invoice.setGoodCode(request.getInvoiceGoodCode());

            var extractResponse = vendorInvoiceService.saveExtractInvoiceData(request, buyer, invoice, isInstallment);
            if (!extractResponse.isSuccess() || extractResponse.getContent() == null) {
                request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                request.setExporterMessage(extractResponse.getMessage());
                response.setErrorCode(OpesStatusCode.BIND_ERROR);
                response.addMessage(request.getExporterMessage());
                logExportingError(request, request.getExporterMessage());
            } else {
                var listPaymentDetail = extractResponse.getContent().getFirst();
                var vInvoice = extractResponse.getContent().getSecond();

                // make sure to update request with total amount.
                request.setTotalBeforeVat(vInvoice.getTotal());
                request.setTotalAfterVat(vInvoice.getAmount());

                if (InvoiceTransactionType.isExport(request.getInvoiceTransaction())) {
                    if (listPaymentDetail.stream().anyMatch(e ->
                            (!StringUtils.hasText(e.getPolNo()) || e.getPolNo().equalsIgnoreCase("NA")))) {
                        request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                        request.setExporterMessage("some payment with policy number is null or empty");
                        response.setErrorCode(OpesStatusCode.BIND_ERROR);
                        response.addMessage(request.getExporterMessage());
                        logExportingError(request, request.getExporterMessage());
                    }
                    var listExport = saveRequestExportInvoiceTransaction(request, listPaymentDetail, vInvoice, response);
                    if (listExport.isEmpty()) {
                        request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
//                        request.setExporterMessage("some payment with policy number is null or empty");
//                        response.setErrorCode(OpesStatusCode.BIND_ERROR);
//                        response.addMessage(request.getExporterMessage());
//                        logExportingError(request, request.getExporterMessage());
                    } else {
                        // fine it is ok to export!
                        invoiceRequestExportRepo.saveAll(listExport);


                        // THIS IS SUCCESS
                        response.setContent(true);
                        request.setExporterMessage("");
                        request.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
                    }
                } else if (InvoiceTransactionType.isCancel(request.getInvoiceTransaction())) {
                    var checkResult = checkOriginInvoiceForAdjustment(request, adjustment, response);
                    if (checkResult.isPresent()) {
                        var originInvoice = checkResult.get();
                        var counter = invoiceRequestAdjustmentRepo.countByPolNoAndAdjustSuccessful(adjustment.getPolNo(), true);
                        if (counter != null && counter > 0) {
                            adjustment.setAdjustMessage("could not cancel invoice, because there are other adjustments!");
                            invoiceRequestAdjustmentRepo.save(adjustment);

                            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                            request.setExporterMessage("could not cancel invoice, because there are other adjustments!");

                            response.setErrorCode(OpesStatusCode.BIND_ERROR);
                            response.addMessage(request.getExporterMessage());
                            logExportingError(request, request.getExporterMessage());
                        } else {
                            AtomicReference<Long> remainTotalBeforeVat = new AtomicReference<>(originInvoice.getTotalBeforeVat());
                            AtomicReference<Long> remainTotalAfterVat = new AtomicReference<>(originInvoice.getTotalAfterVat());

                            if (request.getTotalAfterVat() > remainTotalAfterVat.get()
                                    || request.getTotalBeforeVat() > remainTotalBeforeVat.get()) {
                                request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                                request.setExporterMessage("cancel not correct [request.getTotalAfterVat() > remainTotalAfterVat.get()] " +
                                        "~(" + request.getTotalAfterVat() + " > " + remainTotalAfterVat.get() + ")" +
                                        "~(" + request.getTotalBeforeVat() + " > " + remainTotalBeforeVat.get() + ")"
                                );
                                response.setErrorCode(OpesStatusCode.BIND_ERROR);
                                response.addMessage(request.getExporterMessage());
                                logExportingError(request, request.getExporterMessage());
                            } else {
                                var countExport = invoiceRequestExportRepo.countByRequestId(adjustment.getExportRequestId());
                                if (countExport == null || countExport != 1) {
                                    request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                                    request.setExporterMessage("cancel not correct because there are more than one policy in export invoice requestId: " + adjustment.getExportRequestId());
                                    response.setErrorCode(OpesStatusCode.BIND_ERROR);
                                    response.addMessage(request.getExporterMessage());
                                    logExportingError(request, request.getExporterMessage());
                                } else {
                                    originInvoice.setStatus(InvoiceRequestStatus.CANCEL_PROCESSING);
                                    originInvoice.setLastUpdate(Instant.now());
                                    invoiceRequestRepo.save(originInvoice);

                                    // THIS IS SUCCESS
                                    response.setContent(true);
                                    request.setExporterMessage("");
                                    request.setInvoiceNo(originInvoice.getInvoiceNo());
                                    request.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
                                }

                            }
                        }
                    }
                } else if (InvoiceRequestType.isDecrFeeInvoice(request.getInvReqType())) {
                    var checkResult = checkOriginInvoiceForAdjustment(request, adjustment, response);
                    if (checkResult.isPresent()) {
                        var originInvoice = checkResult.get();
                        AtomicReference<Long> remainTotalBeforeVat = new AtomicReference<>(originInvoice.getTotalBeforeVat());
                        AtomicReference<Long> remainTotalAfterVat = new AtomicReference<>(originInvoice.getTotalAfterVat());

                        var counter = invoiceRequestAdjustmentRepo.countByPolNoAndAdjustSuccessful(adjustment.getPolNo(), true);
                        if (counter != null && counter > 0) {
                            var listId = invoiceRequestAdjustmentRepo.findAllByExportRequestIdAndAdjustSuccessful(originInvoice.getId(), true)
                                    .stream().map(InvoiceRequestAdjustment::getAdjustRequestId).collect(Collectors.toList());
                            invoiceRequestRepo.findAllById(listId).forEach(adjInvoice -> {
                                if (InvoiceRequestType.isDecrFeeInvoice(adjInvoice.getInvReqType())) {
                                    remainTotalBeforeVat.set(remainTotalBeforeVat.get() - adjInvoice.getTotalBeforeVat());
                                    remainTotalAfterVat.set(remainTotalAfterVat.get() - adjInvoice.getTotalAfterVat());
                                } else if (InvoiceRequestType.isIncrFeeInvoice(adjInvoice.getInvReqType())) {
                                    remainTotalBeforeVat.set(remainTotalBeforeVat.get() + adjInvoice.getTotalBeforeVat());
                                    remainTotalAfterVat.set(remainTotalAfterVat.get() + adjInvoice.getTotalAfterVat());
                                }
                            });
                        }

                        if (request.getTotalAfterVat() > remainTotalAfterVat.get()
                                || request.getTotalBeforeVat() > remainTotalBeforeVat.get()) {
                            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
                            request.setExporterMessage("DecrFeeInvoice not correct [request.getTotalAfterVat() > remainTotalAfterVat.get()]" +
                                    " ~(" + request.getTotalAfterVat() + " > " + remainTotalAfterVat.get() + ")" +
                                    " ~(" + request.getTotalBeforeVat() + " > " + remainTotalBeforeVat.get() + ")"
                            );
                            response.setErrorCode(OpesStatusCode.BIND_ERROR);
                            response.addMessage(request.getExporterMessage());
                            logExportingError(request, request.getExporterMessage());
                        } else {

                            // THIS IS SUCCESS
                            response.setContent(true);
                            request.setExporterMessage("");
                            request.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
//                            if (InvoiceRequestType.INV_TER_REFUND.getValue().equals(request.getInvReqType())) {
//                                // invoice has not any adjustment before
//                                if (counter == null || counter == 0) {
//
//                                    // in-case save month with export then change adjustment to cancel!
//                                    var exportTime = LocalDateTime.ofInstant(originInvoice.getInvoiceExportDate(), DateTimeUtil.ZONE_ID_HANOI);
//                                    var nowInLocal = LocalDateTime.now();
//                                    if (nowInLocal.getYear() == exportTime.getYear()
//                                            && nowInLocal.getMonthValue() == exportTime.getMonthValue()
//                                            && (nowInLocal.getYear() < 2025 || (nowInLocal.getYear() == 2025 && nowInLocal.getMonthValue() < 6))) {
//                                        // same month and year and there are no change before
//                                        var countExport = invoiceRequestExportRepo.countByRequestId(adjustment.getExportRequestId());
//                                        if (countExport != null && countExport == 1) {
//                                            adjustment.setAdjustInvReqType(InvoiceRequestType.CANCEL_INVOICE.getValue());
//                                            adjustment.setAdjustMessage("same month & year with export then be change to cancel");
//                                            invoiceRequestAdjustmentRepo.save(adjustment);
//
//                                            originInvoice.setStatus(InvoiceRequestStatus.CANCEL_PROCESSING);
//                                            originInvoice.setLastUpdate(Instant.now());
//                                            invoiceRequestRepo.save(originInvoice);
//
//                                            request.setInvReqType(adjustment.getAdjustInvReqType());
//                                            request.setInvoiceTransaction(InvoiceTransactionType.cancel);
//                                        } else {
//                                            adjustment.setAdjustMessage("same month & year with export but there are more than one policy in the same invoice!");
//                                            invoiceRequestAdjustmentRepo.save(adjustment);
//                                        }
//                                    }
//                                }
//                            }
                        }
                    }
                } else {

                    var checkResult = checkOriginInvoiceForAdjustment(request, adjustment, response);
                    if (checkResult.isPresent()) {
                        // THIS IS SUCCESS
                        response.setContent(true);
                        request.setExporterMessage("");
                        request.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
                    }
                }

            }


            request.setChannel(invoice.getChannel());
            if (InvoiceRequestStatus.READY_TO_SUBMIT.equals(request.getStatus())
                    && !InvoiceTransactionType.isExport(request.getInvoiceTransaction())
                    && adjustment != null) {
                adjustment.setTotalAfterVat(request.getTotalAfterVat());
                adjustment.setTotalBeforeVat(request.getTotalBeforeVat());
                if (StringUtils.hasText(adjustment.getAdjustMinutesFile())) {
                    adjustment.setAdjustMinutesFile("INV" + request.getAccessCode() + ".pdf");
                }


//                if (InvoiceRequestType.INV_TER_REFUND.getValue().equals(request.getInvReqType())
//                    || InvoiceRequestType.CANCEL_INVOICE.getValue().equals(request.getInvReqType())){
//                    if (StringUtils.hasText(request.getInvoiceTaxCode())){
//                        adjustment.setAdjustMessage("stopped processing in-case terminated policy for legal entity!");
//                        adjustment.setAdjustSuccessful(true);
//
//                        request.setExporterMessage("stopped processing in-case terminated policy for legal entity!");
//                        request.setStatus(InvoiceRequestStatus.CANCEL_DONE);
//                    }
//                }

                invoiceRequestAdjustmentRepo.save(adjustment);
            }

            invoiceRequestRepo.saveAndFlush(request);
        } else {
            response.setContent(false);
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.setMessage(result.getMessage());
            request.setStatus(InvoiceRequestStatus.PENDING_ERROR);
            request.setExporterMessage(result.getMessage());
            logExportingError(request, request.getExporterMessage());
        }

        return response;
    }


//    private OpesResponseDto<Boolean> getAndExtractInvoiceDataFromLegacyPackage(InvoiceRequest request) {
//        var data = policiesService.getPolicyDataExcludePoliciesService(request.getPolNo()).get(0);
//        var buyer = paymentBuyerRepo.findOneByRequestId(request.getId());
//        return vendorInvoiceService.saveExtractInvoiceDataNotInPoliciesService(request, buyer, data);
//    }

    /**
     * Insert the 'request' to the invoice-request table if it doesn't exist
     *
     * @param request
     * @param force
     * @return
     */
    public OpesResponseDto<Boolean> submitInvoiceToExportNow(InvoiceRequest request, boolean force) {
        log.info("begin export request: {}", request.getId());
        var response = new OpesResponseDto<Boolean>();

        if (!cacheConfig.enableAllowedExportInvoice()) {
            // update request to db
            request.setStatus(InvoiceRequestStatus.EXPORT_DISALLOWED);
            request.setLastUpdate(Instant.now());
            invoiceRequestRepo.saveAndFlush(request);

            // return error message.
            response.setContent(false);
            response.setResponseConde(OpesStatusCode.PERMISSION_DENIED);
            response.appendMessage("config [enableAllowedExportInvoice = false]");
            return response;
        }

        var progConfigCheck = cacheInvoices.findOneByProgCode(request.getProgCode());

        if (progConfigCheck.isEmpty()) {
            request.setStatus(InvoiceRequestStatus.PROG_CODE_DISALLOWED);
            request.setLastUpdate(Instant.now());
            invoiceRequestRepo.saveAndFlush(request);
//            monitoringServices.sendAlert("Invoice PROD_CODE: "+request.getProgCode()+" is not allow to export","request id: "+request.getId(), request);
            log.info("Invoice PROD_CODE: {} is not allow to export", request.getProgCode());
            response.setMessage("Invoice for " + request.getProgCode() + " is not allow to export!");
            response.setContent(false);
            return response;
        }

        if (force || request.getStatus().equals(InvoiceRequestStatus.PENDING)
                || request.getStatus().equals(InvoiceRequestStatus.SUBMISSION_PROCESSING)
                || request.getStatus().equals(InvoiceRequestStatus.EXPORT_WAITING)
                || request.getStatus().equals(InvoiceRequestStatus.READY_TO_SUBMIT)
        ) {
            var readyStatus = InvoiceRequestStatus.READY_TO_SUBMIT;
            if (cacheConfig.enablePilotMode()) {
                readyStatus = InvoiceRequestStatus.ON_HOLD_TO_CHECK;
            } else {
                if (!InvoiceTransactionType.isDirectTrans(request.getInvoiceTransaction())) {
                    if (InvoiceRequestType.isModifiedInvoice(request.getInvReqType())) {
                        request.setInvoiceTransaction(InvoiceTransactionType.adjust);
                        if (!progConfigCheck.get().isAllowAdjust()) {
                            readyStatus = InvoiceRequestStatus.ON_HOLD_TO_CHECK;
                        }
                    } else if (InvoiceRequestType.isCancelInvoice(request.getInvReqType())) {
                        request.setInvoiceTransaction(InvoiceTransactionType.cancel);
                        if (!progConfigCheck.get().isAllowCancel()) {
                            readyStatus = InvoiceRequestStatus.ON_HOLD_TO_CHECK;
                        }
                    } else {
                        request.setInvoiceTransaction(InvoiceTransactionType.export);
                        if (!progConfigCheck.get().isAllowExport()) {
                            readyStatus = InvoiceRequestStatus.ON_HOLD_TO_CHECK;
                        }
                    }
                }

            }

            response = vendorInvoiceService.submitInvoiceToExport(request, readyStatus);

            if (response.isSuccess() && response.getContent()) {

            } else {

            }

        } else {
            log.info("can not export request: {} because status is: {}", request.getId(), request.getStatus());
            response.setResponseConde(OpesStatusCode.ARGUMENT_NOT_VALID);
            response.appendMessage("invoice in processing...");
            response.setContent(false);
        }

        return response;
    }

    @Override
    public OpesResponseDto<Boolean> submitInvoiceToExport(Long requestId, boolean force) {
        OpesResponseDto<Boolean> response = new OpesResponseDto<>();

        if (cacheInvoices.getRequestIdsWaitingExportInProcessing().contains(requestId)) {
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.appendMessage("there is a processing with requestId: " + requestId);
            return response;
        }

        // make sure the request should be handled only on this.
        cacheInvoices.getRequestIdsWaitingExportInProcessing().add(requestId, 3, TimeUnit.MINUTES);

        var requestCheck = invoiceRequestRepo.findById(requestId);
        if (requestCheck.isPresent()) {
            var request = requestCheck.get();
            if (!force && vendorInvoiceService.hasExtractInvoiceData(request)) {
                cacheInvoices.getRequestIdsWaitingExportInProcessing().remove(requestId);
                return submitInvoiceToExportNow(request, force);
            } else {
                var prog = cacheInvoices.findOneByProgCode(request.getProgCode());
                if (prog.isPresent() && prog.get().isAllowExport()) {

                    /*
                     *   Extract data from business service.
                     * */
                    var invoiceCoreDetail = invoiceCoreDetailRepo.findOneByRequestId(requestId);
                    if (invoiceCoreDetail == null && !request.getIsIdit()) {
                        response = extractInvoiceDataToSubmit(request, false);
                    } else {
                        response = extractInvoiceDataFromCoreToSubmit(request);
                    }

                    cacheInvoices.getRequestIdsWaitingExportInProcessing().remove(requestId);
                    // if ok then exports/
                    if (response.isSuccess() && response.getContent() != null && response.getContent()) {
                        return submitInvoiceToExportNow(request, force);
                    } else {
                        log.info("has program and can not export request: {}, message: {}", requestId, response.getMessage());
                    }
                } else {
                    cacheInvoices.getRequestIdsWaitingExportInProcessing().remove(requestId);
                    log.info("request not found: " + requestId + " could not found progCode:" + request.getProgCode());
                    response.setContent(false);
                    response.setErrorCode(OpesStatusCode.BIND_ERROR);
                    response.appendMessage("request not found: " + requestId + " could not found progCode:" + request.getProgCode());
                }

            }
        } else {
            log.info("request not found: {}", requestId);
            response.setContent(false);
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.appendMessage("request not found: " + requestId);
        }
        return response;
    }
}
