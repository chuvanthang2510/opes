package vn.com.opes.invoices.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.docengine.DocEngineClientService;
import vn.com.opes.integration.docengine.dto.DocDataDto;
import vn.com.opes.integration.docengine.dto.Priority;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.costs.InvoiceTransactionType;
import vn.com.opes.invoices.dao.domain.*;
import vn.com.opes.invoices.dao.repos.*;
import vn.com.opes.invoices.dto.PolTerminateReasonItem;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.utils.DateUtils;
//import vn.com.opes.invoices.utils.DocumentUtils;
import vn.com.opes.invoices.utils.NumberUtils;

import javax.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class DocumentGeneratorService {

    @Value("${doc-engine.config.cert.tagCode}")
    private String certTagCode;
    @Value("${doc-engine.config.cert.templateModifiedInv}")
    private String templateModifiedInv;
    @Value("${doc-engine.config.cert.templateCancelInv}")
    private String templateCancelInv;
    @Value("${doc-engine.config.cert.showSignTime}")
    private Boolean showSignTime;
    @Value("${doc-engine.config.cert.priority}")
    private Integer priority;
    @Value("${doc-engine.config.cert.certPrefix}")
    private String certPrefix;
    @Value("${invoiceMinutes.changedAttribute.attributeName}")
    private String attributeName;
    @Value("${invoiceMinutes.changedAttribute.attributeAddr}")
    private String attributeAddr;
    @Value("${invoiceMinutes.changedAttribute.attributeProduct}")
    private String attributeProduct;
    @Value("${invoiceMinutes.changedAttribute.attributeTax}")
    private String attributeTax;

    private final DocEngineClientService docEngineClientService;
//    private final InvoiceMinutesRepo invoiceMinutesRepo;
    private final InvoiceRequestRepo invoiceRequestRepo;
    private final VnptInvInvoiceRepo vnptInvInvoiceRepo;
    private final VnptInvProductRepo vnptInvProductRepo;
    private final InvoiceCancellationRepo invoiceCancellationRepo;
    private final InvoicePoliciesService invoicePoliciesService;
    private final InvoiceRequestAdjustmentRepo invoiceRequestAdjustmentRepo;
    private final InvoiceGovInformRepo invoiceGovInformRepo;


    public void checkAndMakeGovInformAdjustInfoBuyerChange(InvoiceRequest request, InvoiceRequest orgInvoiceRequest){
        var informGov = invoiceGovInformRepo.findByRequestId(request.getId()).orElse(new InvoiceGovInform(request));
        if (InvoiceRequestStatus.PENDING.equals(informGov.getStatus())
                || InvoiceRequestStatus.PENDING_ERROR.equals(informGov.getStatus())){
            informGov.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
            informGov.setLastUpdate(Instant.now());
        }
        if (!StringUtils.hasText(informGov.getInvoiceNo())){
            informGov.setInvoiceNo(orgInvoiceRequest.getInvoiceNo());
        }
        informGov.setInvoiceTransaction(InvoiceTransactionType.adjust);
        informGov.setReason("Điểu chỉnh do sai sót nhập liệu");
        invoiceGovInformRepo.save(informGov);
    }

    public void checkAndMakeGovInformExplainInfo(InvoiceRequest request){
        var informGov = invoiceGovInformRepo.findByRequestId(request.getId()).orElse(new InvoiceGovInform(request));
        if (InvoiceRequestStatus.PENDING.equals(informGov.getStatus())
                || InvoiceRequestStatus.PENDING_ERROR.equals(informGov.getStatus())){
            informGov.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
            informGov.setLastUpdate(Instant.now());
        }
        informGov.setInvoiceTransaction(InvoiceTransactionType.export);
        invoiceGovInformRepo.save(informGov);
    }

    public void checkAndMakeGovInformCancel(InvoiceRequest request, String reason){
        var informGov = invoiceGovInformRepo.findByRequestId(request.getId()).orElse(new InvoiceGovInform(request));
        if (InvoiceRequestStatus.PENDING.equals(informGov.getStatus())
            || InvoiceRequestStatus.PENDING_ERROR.equals(informGov.getStatus())){
            informGov.setStatus(InvoiceRequestStatus.READY_TO_SUBMIT);
            informGov.setLastUpdate(Instant.now());
        }
        informGov.setInvoiceTransaction(InvoiceTransactionType.cancel);
        informGov.setReason(reason);
        invoiceGovInformRepo.save(informGov);
    }


    public DocDataDto generateCancelInvDocument(InvoiceRequestAdjustment invoiceRequestAdjustment, Boolean willRemakeFile) {
        try {
            if (!StringUtils.hasText(invoiceRequestAdjustment.getExportAccessCode())) {
                log.error("generateModifiedInvDocument(): Cannot generate the minutes for the modified invoice with requestId {} because value of the column adjustedInvKey is empty.", invoiceRequestAdjustment.getExportAccessCode());
                return null;
            }

            var invoiceRequest = invoiceRequestRepo.findById(invoiceRequestAdjustment.getAdjustRequestId()).get();
            var orgInvoiceRequest = invoiceRequestRepo.findById(invoiceRequestAdjustment.getExportRequestId())
                    .orElseThrow(() -> new EntityNotFoundException("generateModifiedInvDocument(): The accessCode " + invoiceRequestAdjustment.getExportAccessCode() + " cannot be found"));

            DocDataDto docDataDto = new DocDataDto();

            docDataDto.setChannel(invoiceRequest.getChannel());
            docDataDto.setTagCode(certTagCode);
            docDataDto.setShowSignTime(showSignTime);
            docDataDto.setPriority(priority);
            docDataDto.setName(templateCancelInv);

            var vnptInvInvoice = vnptInvInvoiceRepo.findFirstByRequestId(invoiceRequest.getId()).orElse(null);
            if (vnptInvInvoice == null) {
                log.error("generateModifiedInvDocument(): can not find vnptInvInvoice with requestId {}", invoiceRequest.getId());
                return null;
            }

            var orgVnptInvInvoice = vnptInvInvoiceRepo.findFirstByRequestId(orgInvoiceRequest.getId()).orElse(null);
            if (orgVnptInvInvoice == null) {
                log.error("generateModifiedInvDocument(): can not find orgVnptInvInvoice with requestId {}", invoiceRequest.getId());
                return null;
            }
            var reason = getTerminateReason(invoiceRequest);

            // GOV - INFORM
            checkAndMakeGovInformCancel(invoiceRequest,reason);

            Map<String, Object> docParams = new HashMap<>();
            docParams.put("number", vnptInvInvoice.getId());
            docParams.put("terminationDate", Optional.ofNullable(invoiceRequest.getInvoiceExportDate()).map(d -> DateUtils.convertInstant(d, DateUtils.CERTIFICATE_DATE_PATTERN)).orElse(""));
            docParams.put("ownerName", orgVnptInvInvoice.getBuyer());
            docParams.put("ownerAddress", orgVnptInvInvoice.getCustAddress());
            docParams.put("ownerIdNo", Optional.ofNullable(orgVnptInvInvoice.getCustTaxCode()).orElse(""));
            docParams.put("serialOld", orgInvoiceRequest.getInvoiceSerial());
            docParams.put("invoiceNo", orgInvoiceRequest.getInvoiceNo());
            docParams.put("invoiceExportDate", Optional.ofNullable(orgInvoiceRequest.getInvoiceExportDate()).map(d -> DateUtils.convertInstant(d, DateUtils.CERTIFICATE_DATE_PATTERN)).orElse(""));
            docParams.put("feeVat", NumberUtils.formatNumber(orgVnptInvInvoice.getAmount()));
            docParams.put("feeVatText", NumberUtils.convertMoneyText(orgVnptInvInvoice.getAmount()));
            docParams.put("terminationReason", reason);

            List<Map<String, String>> policyChanges = new ArrayList<>();
            AtomicInteger changeOrder = new AtomicInteger(1);

            var orgProductList = vnptInvProductRepo.findAllByRequestId(orgVnptInvInvoice.getRequestId());
            var productList = vnptInvProductRepo.findAllByRequestId(vnptInvInvoice.getRequestId());

            var orgProductMap = orgProductList.stream().collect(Collectors.toMap(VnptInvProduct::getProdName, Function.identity()));

            for (VnptInvProduct invProduct : productList) {
                var orgProduct = orgProductMap.get(invProduct.getProdName());
                if (orgProduct != null) {
                    Map<String, String> item = new HashMap<>() {{
                        put("index", String.valueOf(changeOrder.getAndIncrement()));
                        put("polNo", orgProduct.getExtra1());
                        put("productName", orgProduct.getProdName());
                        put("feeNoVat", NumberUtils.formatNumber(orgProduct.getAmount()));
                        put("feeWithVat", NumberUtils.formatNumber(invProduct.getAmount()));
                        put("vatAmount", NumberUtils.formatNumber(orgProduct.getVatAmount()));
                    }};
                    policyChanges.add(item);
                }
            }

            docParams.put("policyChanges", policyChanges);
            docDataDto.setDocParams(docParams);
            if (!StringUtils.hasText(invoiceRequestAdjustment.getAdjustMinutesFile())){
                String fCode = "INV"+invoiceRequest.getAccessCode()+".pdf";
                invoiceRequestAdjustment.setAdjustMinutesFile(fCode);
                invoiceRequestAdjustmentRepo.updateMinuteFileById(fCode, invoiceRequestAdjustment.getId());
            }
            docDataDto.setFCode(invoiceRequestAdjustment.getAdjustMinutesFile());

            if (willRemakeFile){
                CompletableFuture.runAsync(() -> docEngineClientService.makeDocument(docDataDto, docDataDto.getTagCode(), Priority.HEIGHT));
            }

            return docDataDto;
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        return null;
    }

    private String getTerminateReason(InvoiceRequest invoiceRequest) {
        var polTerminateReasonRes = invoicePoliciesService.getTerminateParam();
        if (!polTerminateReasonRes.isSuccess()
                || polTerminateReasonRes.getContent() == null
                || CollectionUtils.isEmpty(polTerminateReasonRes.getContent().getPolTerminateReason()))
            return "";

        var invoiceCancellation = invoiceCancellationRepo.findFirstByRequestId(invoiceRequest.getId()).orElse(null);
        if (invoiceCancellation == null) return "Huỷ do sai sót nhập liệu";

        return polTerminateReasonRes.getContent().getPolTerminateReason()
                .stream()
                .filter(ptr -> invoiceCancellation.getTerminateCode().equals(ptr.getValue()))
                .findAny()
                .map(PolTerminateReasonItem::getName)
                .orElse(invoiceCancellation.getTerminateCode());

    }


    /**
     * Generate "OPES_Bien_ban_dieu_chinh_hoa_don" file
     *
     * @param invoiceRequestAdjustment
     * @param willRemakeFile
     * @return
     */
    public DocDataDto generateModifiedInvDocument(InvoiceRequestAdjustment invoiceRequestAdjustment, Boolean willRemakeFile) {
        try {
            if (!StringUtils.hasText(invoiceRequestAdjustment.getExportAccessCode())) {
                log.error("generateModifiedInvDocument(): Cannot generate the minutes for the modified invoice with requestId {} because value of the column adjustedInvKey is empty.", invoiceRequestAdjustment.getAdjustRequestId());
                return null;
            }

            var invoiceRequest = invoiceRequestRepo.findById(invoiceRequestAdjustment.getAdjustRequestId()).get();
            var orgInvoiceRequest = invoiceRequestRepo.findById(invoiceRequestAdjustment.getExportRequestId())
                    .orElseThrow(() -> new EntityNotFoundException("generateModifiedInvDocument(): The accessCode " + invoiceRequestAdjustment.getExportAccessCode() + " cannot be found"));

            DocDataDto docDataDto = new DocDataDto();

            docDataDto.setChannel(orgInvoiceRequest.getChannel());
            docDataDto.setTagCode(certTagCode);
            docDataDto.setShowSignTime(showSignTime);
            docDataDto.setPriority(priority);
            docDataDto.setName(templateModifiedInv);

            var vnptInvInvoice = vnptInvInvoiceRepo.findFirstByRequestId(invoiceRequestAdjustment.getAdjustRequestId()).orElse(null);
            if (vnptInvInvoice == null) {
                log.error("generateModifiedInvDocument(): can not find vnptInvInvoice with requestId {}", invoiceRequest.getId());
                return null;
            }

            var orgVnptInvInvoice = vnptInvInvoiceRepo.findFirstByRequestId(orgInvoiceRequest.getId()).orElse(null);

            if (orgVnptInvInvoice == null) {
                log.error("generateModifiedInvDocument(): can not find vnptInvInvoice with requestId {}", orgInvoiceRequest.getId());
                return null;
            }

            Map<String, Object> docParams = new HashMap<>();
            docParams.put("number", vnptInvInvoice.getId());
            docParams.put("changeDate", Optional.ofNullable(invoiceRequest.getInvoiceExportDate()).map(d -> DateUtils.convertInstant(d, DateUtils.CERTIFICATE_DATE_PATTERN)).orElse(""));
            docParams.put("ownerName", orgVnptInvInvoice.getBuyer());
            docParams.put("ownerAddress", orgVnptInvInvoice.getCustAddress());
            docParams.put("ownerIdNo", Optional.ofNullable(orgVnptInvInvoice.getCustTaxCode()).orElse(""));
            docParams.put("invoiceNo", orgInvoiceRequest.getInvoiceNo());
            docParams.put("invoiceExportDate", Optional.ofNullable(orgInvoiceRequest.getInvoiceExportDate()).map(d -> DateUtils.convertInstant(d, DateUtils.CERTIFICATE_DATE_PATTERN)).orElse(""));
            docParams.put("serialOld", orgInvoiceRequest.getInvoiceSerial());
            docParams.put("changeNo", invoiceRequestAdjustment.getPolNo());

            docParams.put("newInvoiceNo", invoiceRequestAdjustment.getAdjustInvoiceNo());
            docParams.put("serialNew", invoiceRequest.getInvoiceSerial());
            docParams.put("newInvoiceExportDate", Optional.ofNullable(invoiceRequest.getInvoiceExportDate()).map(d -> DateUtils.convertInstant(d, DateUtils.CERTIFICATE_DATE_PATTERN)).orElse(""));

            List<Map<String, String>> policyChanges = new ArrayList<>();
            AtomicInteger changeOrder = new AtomicInteger(1);
            var buyerDataChanged = compareBuyerData(changeOrder, orgVnptInvInvoice, vnptInvInvoice);
            if (!buyerDataChanged.isEmpty()){
                policyChanges.addAll(buyerDataChanged);
                if (invoiceRequestAdjustment.getHasBuyerChange() == null || !invoiceRequestAdjustment.getHasBuyerChange()){
                    invoiceRequestAdjustment.setHasBuyerChange(true);
                    invoiceRequestAdjustmentRepo.saveAndFlush(invoiceRequestAdjustment);
                }
                checkAndMakeGovInformAdjustInfoBuyerChange(invoiceRequest, orgInvoiceRequest);
            }
            else{
                invoiceRequestAdjustment.setHasBuyerChange(false);
                invoiceRequestAdjustmentRepo.saveAndFlush(invoiceRequestAdjustment);
            }

            policyChanges.addAll(compareInvoiceProduct(changeOrder, invoiceRequest, orgVnptInvInvoice, vnptInvInvoice));

            docParams.put("policyChanges", policyChanges);
            docDataDto.setDocParams(docParams);

            if (!StringUtils.hasText(invoiceRequestAdjustment.getAdjustMinutesFile())){
                String fCode = "INV"+invoiceRequest.getAccessCode()+".pdf";
                invoiceRequestAdjustment.setAdjustMinutesFile(fCode);
                invoiceRequestAdjustmentRepo.updateMinuteFileById(fCode, invoiceRequestAdjustment.getId());
            }

            docDataDto.setFCode(invoiceRequestAdjustment.getAdjustMinutesFile());

            if (willRemakeFile){
                CompletableFuture.runAsync(() -> docEngineClientService.makeDocument(docDataDto, docDataDto.getTagCode(), Priority.HEIGHT));
            }

            return docDataDto;
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return null;
    }

    private List<Map<String, String>> compareInvoiceProduct(AtomicInteger changeOrder, InvoiceRequest invoiceRequest, VnptInvInvoice orgVnptInvInvoice, VnptInvInvoice vnptInvInvoice) {
        List<Map<String, String>> policyChanges = new ArrayList<>();

        if (InvoiceRequestType.ADJ_UNCHANGED_FEE.getValue().equals(invoiceRequest.getInvReqType()))
            return policyChanges;

        var orgProductList = vnptInvProductRepo.findAllByRequestId(orgVnptInvInvoice.getRequestId());
        var productList = vnptInvProductRepo.findAllByRequestId(vnptInvInvoice.getRequestId());

        var orgProductMap = orgProductList.stream().collect(Collectors.toMap(VnptInvProduct::getProdName, Function.identity()));

        for (VnptInvProduct invProduct : productList) {
            var orgProduct = orgProductMap.get(invProduct.getProdName());
            if (orgProduct != null) {
                policyChanges.add(createChangedItem(changeOrder.getAndIncrement(),
                        attributeProduct,
                        NumberUtils.formatNumber(orgProduct.getAmount()),
                        NumberUtils.formatNumber(orgProduct.getAmount() - Math.abs(invProduct.getAmount())),
                        InvoiceRequestType.isDecrFeeInvoice(invoiceRequest.getInvReqType()) ? -invProduct.getAmount() : invProduct.getAmount())
                );
            }
        }

        return policyChanges;
    }

    private List<Map<String, String>> compareBuyerData(AtomicInteger changeOrder, VnptInvInvoice orgPaymentBuyer, VnptInvInvoice vnptInvoice) {
        List<Map<String, String>> policyChanges = new ArrayList<>();
        if (!orgPaymentBuyer.getBuyer().equals(vnptInvoice.getBuyer())) {
            policyChanges.add(createChangedItem(changeOrder.getAndIncrement(), attributeName, orgPaymentBuyer.getBuyer(), vnptInvoice.getBuyer(), 0L));
        }

        if (!orgPaymentBuyer.getCustAddress().equals(vnptInvoice.getCustAddress())) {
            policyChanges.add(createChangedItem(changeOrder.getAndIncrement(), attributeAddr, orgPaymentBuyer.getCustAddress(), vnptInvoice.getCustAddress(), 0L));
        }

//        if ((StringUtils.isEmpty(vnptInvoice.getCustTaxCode()) && StringUtils.hasText(orgPaymentBuyer.getCustTaxCode()))
//                || (StringUtils.hasText(vnptInvoice.getCustTaxCode()) && StringUtils.isEmpty(orgPaymentBuyer.getCustTaxCode()))
//                || (StringUtils.hasText(vnptInvoice.getCustTaxCode()) && StringUtils.hasText(orgPaymentBuyer.getCustTaxCode()) && !orgPaymentBuyer.getCustTaxCode().equals(vnptInvoice.getCustTaxCode()))
//        ) {
//            policyChanges.add(createChangedItem(changeOrder.getAndIncrement(),
//                    attributeTax,
//                    Optional.ofNullable(orgPaymentBuyer.getCustTaxCode()).orElse(""),
//                    Optional.ofNullable(vnptInvoice.getCustTaxCode()).orElse(""),
//                    0L
//            ));
//        }

        return policyChanges;
    }

    private Map<String, String> createChangedItem(int idx, String attribute, String oldValue, String newValue, long diffAmount) {
        return new HashMap<>() {{
            put("index", String.valueOf(idx));
            put("attributeName", attribute);
            put("oldValue", oldValue);
            put("newValue", newValue);
            put("note", NumberUtils.formatNumber(diffAmount));
        }};
    }

//    private void addInvoiceMinutes(InvoiceMinutes invoiceMinutes, InvoiceRequest invoiceRequest, String fCode, String type) {
//        if (invoiceMinutes.getId() == null) {
//            invoiceMinutes.setRequestId(invoiceRequest.getId());
//            invoiceMinutes.setFCode(fCode);
//            invoiceMinutes.setType(type);
//            invoiceMinutesRepo.save(invoiceMinutes);
//        } else {
//            invoiceMinutes.setFCode(fCode);
//            invoiceMinutesRepo.updateLastUpdate(fCode, invoiceRequest.getId());
//        }
//    }
}
