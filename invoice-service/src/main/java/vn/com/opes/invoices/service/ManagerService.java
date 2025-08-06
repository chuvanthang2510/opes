package vn.com.opes.invoices.service;


import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
//import vn.com.opes.invoices.jobs.ScheduleDbWaiting;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.policies.com.KafkaMessagePolicyReader;
import vn.com.opes.integration.policies.dto.kafka.KafkaPolicyInvoiceDto;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.costs.InvoiceTransactionType;
import vn.com.opes.invoices.dao.domain.*;
import vn.com.opes.invoices.dao.repos.*;
import vn.com.opes.invoices.dto.PaymentBuyerDto;
import vn.com.opes.invoices.utils.NumberUtils;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class ManagerService {

    private final InvoiceTask01SubmitService invoiceTask01SubmitService;
    private final InvoiceTask03UpdateService invoiceTask03UpdateService;
    private final InvoiceTask04EmailSender invoiceTask04EmailSender;
    private final InvoiceTask05GovInform invoiceTask05GovInform;
    private final PaymentDetailRepo paymentDetailRepo;
    private final InvoiceRequestCancelDirectRepo invoiceRequestCancelDirectRepo;
    private final InvoiceRequestRepo invoiceRequestRepo;
    private final InvoiceRequestExportRepo invoiceRequestExportRepo;
    private final InvoiceRequestAdjustmentRepo invoiceRequestAdjustmentRepo;
    private final KafkaMessagePolicyReader kafkaMessagePolicyReader;
    private final InvoiceReceiverService invoiceReceiverService;
    private final DocumentGeneratorService documentGeneratorService;
    private final ViewSummaryTransactionRepo viewSummaryTransactionRepo;


    private final PaymentBuyerRepo paymentBuyerRepo;
    private final VnptInvRepo vnptInvRepo;
    private final VnptInvProductRepo vnptInvProductRepo;
    private final VnptInvInvoiceRepo vnptInvInvoiceRepo;


    public OpesResponseDto<Boolean> sendGovInformInvoice(Long requestId, boolean force) {
        return invoiceTask05GovInform.informGovInvoice(requestId, force);
    }


    public OpesResponseDto<?> invokeReceiveKafkaIMessage(String kafkaSimulateMessage) throws JsonProcessingException {
        var policyInvoiceEventDto = kafkaMessagePolicyReader.readPolicyInvoiceMessage(kafkaSimulateMessage);
        if (policyInvoiceEventDto.getContent() != null) {
            var policyInvoiceInfo = policyInvoiceEventDto.getContent();
            return invoiceReceiverService.requestExport(
                    policyInvoiceInfo
            );
        }

        return OpesResponseDto.of(true);
    }

    public OpesResponseDto<?> invokeReceiveKafkaInvoice(KafkaPolicyInvoiceDto policyInvoiceInfo) {
        return invoiceReceiverService.requestExport(
                policyInvoiceInfo
        );
    }


    public OpesResponseDto<Boolean> setInvoiceStatus(Long requestId, String status, boolean hasLastUpdate) {
        invoiceRequestRepo.findById(requestId).ifPresent(req -> {
            req.setStatus(status);
            if (hasLastUpdate) {
                req.setLastUpdate(Instant.now());
            }
            invoiceRequestRepo.save(req);
        });
        return OpesResponseDto.of(true);
    }


    public OpesResponseDto<Boolean> setRevokeInvoiceGoodCode(String goodCode) {
        invoiceRequestRepo.findOneByInvoiceGoodCode(goodCode).ifPresent(req -> {
            if (InvoiceTransactionType.isExport(req.getInvoiceTransaction())) {
                invoiceRequestExportRepo.deleteByRequestId(req.getId());
            } else {
                invoiceRequestAdjustmentRepo.deleteByAdjustRequestId(req.getId());
            }
            var bk = new InvoiceRequestDirectChange(req);
            bk.setChangeMessages("invoke del");
            invoiceRequestCancelDirectRepo.save(bk);

            req.setStatus(InvoiceRequestStatus.DELETE);
            req.setInvoiceGoodCode(req.getId() + "");
            req.setExporterMessage(req.getInvoiceGoodCode());
            req.setLastUpdate(Instant.now());

            invoiceRequestRepo.save(req);
        });

        paymentDetailRepo.deleteByInvoiceGoodCode(goodCode);

        return OpesResponseDto.of(true);
    }

    public OpesResponseDto<Boolean> setDirectAdjustTransSpecial01(Long requestId, String suffixGoodCode, InvoiceRequestType adjType) {
        var adjustRequest = invoiceRequestRepo.findById(requestId);
        if (adjustRequest.isPresent()) {
            var adjusted = adjustRequest.get();
            var adjustChecking = invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(adjusted.getId());
            if (InvoiceTransactionType.isAdjust(adjusted.getInvoiceTransaction())) {
                var adjustCheckingObj = adjustChecking.get();
                var bk = new InvoiceRequestDirectChange(adjusted);
                bk.setChangeMessages("Điểu chỉnh lại hoá đơn giảm");
                invoiceRequestCancelDirectRepo.save(bk);

                var request = invoiceReceiverService.newInvoiceRequest(adjusted.getInvoiceGoodCode() + "." + suffixGoodCode.toUpperCase(), adjusted.getProgCode(), adjusted.getExecutionType());
//                request.setStatus(InvoiceRequestStatus.SUBMISSION_PROCESSING);
//                request.setInvoiceTransaction(InvoiceTransactionType.directCancel);
                request.setInvReqType(adjType.getValue());
                request.setAdjustedInvKey(adjusted.getAdjustedInvKey());
                request.setInvReqType(adjType.getValue());
                request.setInvoiceTransaction(adjType.getTransaction());
                request.setTotalAfterVat(adjusted.getTotalAfterVat());
                request.setTotalBeforeVat(adjusted.getTotalBeforeVat());

                var saveRequest = invoiceRequestRepo.saveAndFlush(request);

                var adjsutment = invoiceReceiverService.createRequestAdjustment(
                        saveRequest,
                        adjType,
                        adjustCheckingObj.getPolNo(),
                        saveRequest,
                        adjustCheckingObj.getAdjustPolChangedId(),
                        adjustCheckingObj.getAdjustPolEndorsementNo()
                );
                adjsutment.setExportRequestId(adjustCheckingObj.getExportRequestId());
                adjsutment.setExportInvoiceNo(adjustCheckingObj.getExportInvoiceNo());
                adjsutment.setExportAccessCode(adjustCheckingObj.getExportAccessCode());
                adjsutment.setExportGoodCode(adjustCheckingObj.getExportGoodCode());
                invoiceRequestAdjustmentRepo.save(adjsutment);


                // save buyer
                var buyerDto = new PaymentBuyerDto(paymentBuyerRepo.findOneByRequestId(adjusted.getId()));
                paymentBuyerRepo.saveAndFlush(new PaymentBuyer(buyerDto, saveRequest.getId()));

                // save VNPT invoices
                var inv = new VnptInv();
                inv.setAccessCode(saveRequest.getAccessCode());
                inv.setRequestId(saveRequest.getId());
                var saveInv = vnptInvRepo.saveAndFlush(inv);
                var mapperIds = new HashMap<Long, Long>();
                vnptInvInvoiceRepo.findAllByRequestId(adjusted.getId()).forEach(e -> {
                    var obj = new VnptInvInvoice(e);
                    obj.setRequestId(saveRequest.getId());
                    obj.setInvId(saveInv.getId());
                    obj.setTotal(obj.getAmount());
                    obj.setAmount(0L);

                    var saveObj = vnptInvInvoiceRepo.saveAndFlush(obj);
                    mapperIds.put(e.getId(), saveObj.getId());
                });


                var otherList = vnptInvProductRepo.findAllByRequestId(adjusted.getId()).stream().map(e -> {
                    var obj = new VnptInvProduct(e);
                    obj.setTotal(obj.getAmount());
                    obj.setAmount(0L);
                    obj.setRequestId(saveRequest.getId());
                    obj.setInvoiceId(mapperIds.get(e.getInvoiceId()));
                    return obj;
                }).collect(Collectors.toList());
                vnptInvProductRepo.saveAllAndFlush(otherList);


//                if (vnptInvRepo.findOneByRequestId(request.getId()).isPresent()) {
//                    vnptInvRepo.deleteByRequestId(request.getId());
//                    vnptInvInvoiceRepo.deleteByRequestId(request.getId());
//                    vnptInvProductRepo.deleteByRequestId(request.getId());
//                }


                return invoiceTask01SubmitService.submitInvoiceToExportNow(request, true);
            }

            return OpesResponseDto.of(OpesStatusCode.BIND_ERROR, "inv is not export type");
        }
        return OpesResponseDto.of(OpesStatusCode.NOT_FOUND);
    }


    public OpesResponseDto<Boolean> setDirectAdjustTransSpecial02(Long requestId, String suffixGoodCode, InvoiceRequestType adjType) {
        var adjustRequest = invoiceRequestRepo.findById(requestId);
        if (adjustRequest.isPresent()) {
            var adjusted = adjustRequest.get();
            var adjustChecking = invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(adjusted.getId());
            if (InvoiceTransactionType.isAdjust(adjusted.getInvoiceTransaction())) {
                var adjustCheckingObj = adjustChecking.get();
                var bk = new InvoiceRequestDirectChange(adjusted);
                bk.setChangeMessages("Điểu chỉnh lại hoá đơn giảm");
                invoiceRequestCancelDirectRepo.save(bk);

                var request = invoiceReceiverService.newInvoiceRequest(adjusted.getInvoiceGoodCode() + "." + suffixGoodCode.toUpperCase(), adjusted.getProgCode(), adjusted.getExecutionType());
//                request.setStatus(InvoiceRequestStatus.SUBMISSION_PROCESSING);
//                request.setInvoiceTransaction(InvoiceTransactionType.directCancel);

                request.setInvReqType(adjType.getValue());
                request.setAdjustedInvKey(adjusted.getAdjustedInvKey());
                request.setInvReqType(adjType.getValue());
                request.setInvoiceTransaction(adjType.getTransaction());
                request.setTotalAfterVat(adjusted.getTotalAfterVat());
                request.setTotalBeforeVat(adjusted.getTotalBeforeVat());

                var saveRequest = invoiceRequestRepo.saveAndFlush(request);

                var adjsutment = invoiceReceiverService.createRequestAdjustment(
                        saveRequest,
                        adjType,
                        adjustCheckingObj.getPolNo(),
                        saveRequest,
                        adjustCheckingObj.getAdjustPolChangedId(),
                        adjustCheckingObj.getAdjustPolEndorsementNo()
                );
                adjsutment.setExportRequestId(adjustCheckingObj.getExportRequestId());
                adjsutment.setExportInvoiceNo(adjustCheckingObj.getExportInvoiceNo());
                adjsutment.setExportAccessCode(adjustCheckingObj.getExportAccessCode());
                adjsutment.setExportGoodCode(adjustCheckingObj.getExportGoodCode());
                invoiceRequestAdjustmentRepo.save(adjsutment);


                // save buyer
                var buyerDto = new PaymentBuyerDto(paymentBuyerRepo.findOneByRequestId(adjusted.getId()));
                paymentBuyerRepo.saveAndFlush(new PaymentBuyer(buyerDto, saveRequest.getId()));

                // save VNPT invoices
                var inv = new VnptInv();
                inv.setAccessCode(saveRequest.getAccessCode());
                inv.setRequestId(saveRequest.getId());
                var saveInv = vnptInvRepo.saveAndFlush(inv);
                var mapperIds = new HashMap<Long, Long>();
                vnptInvInvoiceRepo.findAllByRequestId(adjusted.getId()).forEach(e -> {
                    var obj = new VnptInvInvoice(e);
                    obj.setRequestId(saveRequest.getId());
                    obj.setInvId(saveInv.getId());
                    obj.setTotal(obj.getAmount());
                    obj.setAmount(obj.getAmount());

                    var saveObj = vnptInvInvoiceRepo.saveAndFlush(obj);
                    mapperIds.put(e.getId(), saveObj.getId());
                });


                var otherList = vnptInvProductRepo.findAllByRequestId(adjusted.getId()).stream().map(e -> {
                    var obj = new VnptInvProduct(e);
                    obj.setTotal(obj.getAmount());
                    obj.setAmount(obj.getAmount());
                    obj.setRequestId(saveRequest.getId());
                    obj.setInvoiceId(mapperIds.get(e.getInvoiceId()));
                    return obj;
                }).collect(Collectors.toList());
                vnptInvProductRepo.saveAllAndFlush(otherList);


//                if (vnptInvRepo.findOneByRequestId(request.getId()).isPresent()) {
//                    vnptInvRepo.deleteByRequestId(request.getId());
//                    vnptInvInvoiceRepo.deleteByRequestId(request.getId());
//                    vnptInvProductRepo.deleteByRequestId(request.getId());
//                }


                return invoiceTask01SubmitService.submitInvoiceToExportNow(request, true);
            }

            return OpesResponseDto.of(OpesStatusCode.BIND_ERROR, "inv is not export type");
        }
        return OpesResponseDto.of(OpesStatusCode.NOT_FOUND);
    }


    public OpesResponseDto<Boolean> setDirectAdjustTransSpecial03VatRate(Long requestId, String suffixGoodCode, String reasonMessage, String taxCode, Integer vatRate, InvoiceRequestType adjType) {
        var adjustRequest = invoiceRequestRepo.findById(requestId);
        if (adjustRequest.isPresent()) {
            var adjusted = adjustRequest.get();
            var adjustChecking = invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(adjusted.getId());
            if (InvoiceTransactionType.isAdjust(adjusted.getInvoiceTransaction())) {
                var adjustCheckingObj = adjustChecking.get();
                var bk = new InvoiceRequestDirectChange(adjusted);
                if (StringUtils.hasText(reasonMessage)) {
                    bk.setChangeMessages(reasonMessage);
                } else {
                    bk.setChangeMessages("Điểu chỉnh lại hoá đơn");
                }

                invoiceRequestCancelDirectRepo.save(bk);

                var request = invoiceReceiverService.newInvoiceRequest(adjusted.getInvoiceGoodCode() + "." + suffixGoodCode.toUpperCase(), adjusted.getProgCode(), adjusted.getExecutionType());
//                request.setStatus(InvoiceRequestStatus.SUBMISSION_PROCESSING);
//                request.setInvoiceTransaction(InvoiceTransactionType.directCancel);

                if (StringUtils.hasText(taxCode)) {
                    request.setInvoiceTaxCode(taxCode);
                }

                request.setInvReqType(adjType.getValue());
                request.setAdjustedInvKey(adjusted.getAdjustedInvKey());
                request.setInvReqType(adjType.getValue());
                request.setInvoiceTransaction(adjType.getTransaction());
                request.setTotalAfterVat(adjusted.getTotalAfterVat());
                request.setTotalBeforeVat(adjusted.getTotalBeforeVat());

                var saveRequest = invoiceRequestRepo.saveAndFlush(request);

                var adjsutment = invoiceReceiverService.createRequestAdjustment(
                        saveRequest,
                        adjType,
                        adjustCheckingObj.getPolNo(),
                        saveRequest,
                        adjustCheckingObj.getAdjustPolChangedId(),
                        adjustCheckingObj.getAdjustPolEndorsementNo()
                );

                adjsutment.setExportRequestId(adjustCheckingObj.getExportRequestId());
                adjsutment.setExportInvoiceNo(adjustCheckingObj.getExportInvoiceNo());
                adjsutment.setExportAccessCode(adjustCheckingObj.getExportAccessCode());
                adjsutment.setExportGoodCode(adjustCheckingObj.getExportGoodCode());
                invoiceRequestAdjustmentRepo.save(adjsutment);


                // save buyer
                var buyerDto = new PaymentBuyerDto(paymentBuyerRepo.findOneByRequestId(adjusted.getId()));
                if (StringUtils.hasText(taxCode)) {
                    buyerDto.setInvoiceTaxCode(taxCode);
                }
                paymentBuyerRepo.saveAndFlush(new PaymentBuyer(buyerDto, saveRequest.getId()));

                // save VNPT invoices
                var inv = new VnptInv();
                inv.setAccessCode(saveRequest.getAccessCode());
                inv.setRequestId(saveRequest.getId());
                var saveInv = vnptInvRepo.saveAndFlush(inv);
                var mapperIds = new HashMap<Long, Long>();
                vnptInvInvoiceRepo.findAllByRequestId(adjusted.getId()).forEach(e -> {
                    var obj = new VnptInvInvoice(e);
                    obj.setRequestId(saveRequest.getId());
                    obj.setInvId(saveInv.getId());
                    obj.setTotal(obj.getAmount());
                    obj.setAmount(obj.getAmount());
                    if (StringUtils.hasText(taxCode)) {
                        obj.setCustTaxCode(taxCode);
                    }

                    var saveObj = vnptInvInvoiceRepo.saveAndFlush(obj);
                    mapperIds.put(e.getId(), saveObj.getId());
                });


                var otherList = vnptInvProductRepo.findAllByRequestId(adjusted.getId()).stream().map(e -> {
                    var obj = new VnptInvProduct(e);
                    obj.setTotal(obj.getAmount());
                    obj.setAmount(obj.getAmount());

                    if (vatRate != null) {
                        obj.setVatRate(vatRate);
                    }

                    obj.setRequestId(saveRequest.getId());
                    obj.setInvoiceId(mapperIds.get(e.getInvoiceId()));
                    return obj;
                }).collect(Collectors.toList());
                vnptInvProductRepo.saveAllAndFlush(otherList);


//                if (vnptInvRepo.findOneByRequestId(request.getId()).isPresent()) {
//                    vnptInvRepo.deleteByRequestId(request.getId());
//                    vnptInvInvoiceRepo.deleteByRequestId(request.getId());
//                    vnptInvProductRepo.deleteByRequestId(request.getId());
//                }


                return invoiceTask01SubmitService.submitInvoiceToExportNow(request, true);
            }

            return OpesResponseDto.of(OpesStatusCode.BIND_ERROR, "inv is not export type");
        }
        return OpesResponseDto.of(OpesStatusCode.NOT_FOUND);
    }


    public OpesResponseDto<Boolean> setDirectExportTrans(Long requestId) {
        var originRequest = invoiceRequestRepo.findById(requestId);
        if (originRequest.isPresent()) {
            var request = originRequest.get();
            if (InvoiceTransactionType.isDirectCancel(request.getInvoiceTransaction())) {
                var bk = new InvoiceRequestDirectChange(request);
                bk.setChangeMessages("khoi phuc lai khoa don");
                invoiceRequestCancelDirectRepo.save(bk);

                var invType = InvoiceRequestType.INV_ORG;
                request.setAccessCode(NumberUtils.uniqueKey());
                request.setInvoiceNo("");
                request.setStatus(InvoiceRequestStatus.SUBMISSION_PROCESSING);
                request.setInvoiceTransaction(InvoiceTransactionType.export);
                request.setInvReqType(invType.getValue());
                request.setAdjustedInvKey("");
                request.setGovInvoiceCode("");
                request.setInvoiceTransferData("");
                request.setInvoiceFileUrl("");
                request.setExecutionCounter(1L);
                request.setInvoiceExportDate(Instant.now());
                invoiceRequestExportRepo.findAllByRequestId(request.getId()).forEach(e -> {
                    e.setIsCancelled(false);
                    invoiceRequestExportRepo.save(e);
                });

//                var adjsutment = invoiceReceiverService.createRequestAdjustment(request,invType,request.getGovInvoiceCode(),request, -requestId);
//                invoiceRequestAdjustmentRepo.save(adjsutment);

//                invoiceReceiverService.insertInvoiceTerminationReason(requestId,message);

                return invoiceTask01SubmitService.submitInvoiceToExportNow(request, true);
            }

            return OpesResponseDto.of(OpesStatusCode.BIND_ERROR, "inv is not export type");
        }
        return OpesResponseDto.of(OpesStatusCode.NOT_FOUND);
    }


    public OpesResponseDto<Boolean> setDirectCancelTrans(Long requestId, String message) {
        var originRequest = invoiceRequestRepo.findById(requestId);
        if (originRequest.isPresent()) {
            var request = originRequest.get();
            if (InvoiceTransactionType.isExport(request.getInvoiceTransaction())) {
                var bk = new InvoiceRequestDirectChange(request);
                bk.setChangeMessages(message);
                invoiceRequestCancelDirectRepo.save(bk);

                var adjType = InvoiceRequestType.CANCEL_INVOICE;
                request.setStatus(InvoiceRequestStatus.SUBMISSION_PROCESSING);
                request.setInvoiceTransaction(InvoiceTransactionType.directCancel);
                request.setInvReqType(adjType.getValue());
                request.setAdjustedInvKey(request.getAccessCode());
                request.setGovInvoiceCode("");
                request.setInvoiceTransferData("");
                request.setInvoiceFileUrl("");
                request.setExecutionCounter(1L);

                var adjsutment = invoiceReceiverService.createRequestAdjustment(
                        request,
                        adjType,
                        request.getGovInvoiceCode(),
                        request,
                        -requestId,
                        invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(request.getId())
                                .map(InvoiceRequestAdjustment::getAdjustPolEndorsementNo)
                                .orElse(null)
                );
                invoiceRequestAdjustmentRepo.save(adjsutment);

                invoiceReceiverService.insertInvoiceTerminationReason(requestId, message);

                return invoiceTask01SubmitService.submitInvoiceToExportNow(request, true);
            }

            return OpesResponseDto.of(OpesStatusCode.BIND_ERROR, "inv is not export type");
        }
        return OpesResponseDto.of(OpesStatusCode.NOT_FOUND);
    }

    public OpesResponseDto<Boolean> setRevokeInvoice(Long requestId) {
        invoiceRequestRepo.findById(requestId).ifPresent(req -> {
            var bk = new InvoiceRequestDirectChange(req);
            bk.setChangeMessages("invoke del");
            invoiceRequestCancelDirectRepo.save(bk);
            invoiceRequestExportRepo.deleteByRequestId(requestId);
            invoiceRequestAdjustmentRepo.deleteByAdjustRequestId(requestId);
            paymentDetailRepo.deleteByRequestId(requestId);
            req.setStatus(InvoiceRequestStatus.DELETE);
            req.setInvoiceGoodCode(requestId + "");
            req.setLastUpdate(Instant.now());
            invoiceRequestRepo.save(req);
        });
        return OpesResponseDto.of(true);
    }

    public OpesResponseDto<Boolean> submitInvoiceToExport(Long requestId, boolean force) {
        return invoiceTask01SubmitService.submitInvoiceToExport(requestId, force);
    }


    public OpesResponseDto<Boolean> sendMailInvoiceToCustomer(Long requestId, boolean force) {
        return invoiceTask04EmailSender.sendMailInvoiceToCustomer(requestId, force);
    }


    public OpesResponseDto<Boolean> checkCQTStatus(Long requestId, boolean force) {
        return invoiceTask03UpdateService.checkCQTStatus(requestId, force);
    }

    public OpesResponseDto<Boolean> checkDownloadInvoicePdfFile(Long requestId, boolean force) {
        return invoiceTask03UpdateService.checkDownloadInvoicePdfFile(requestId, force);
    }

    public OpesResponseDto<?> reportDaily(String date, Boolean isAlamMode) {
        var listResult = viewSummaryTransactionRepo.findAllByExportDate(DateTimeUtil.fromLocalString(date, "yyyy-MM-dd"));
        var mapStatuesSummary = new LinkedHashMap<String, Long>();
        var mapError = new LinkedHashMap<String, Long>();
        var mapProcessing = new LinkedHashMap<String, Long>();
        var mapUkn = new LinkedHashMap<String, Long>();
        var mapDetails = new LinkedHashMap<String, LinkedHashMap<String, List<String>>>();
        var mapReports = new LinkedHashMap<String, Long>();
        var mapTrans = new LinkedHashMap<String, Long>();
        AtomicLong totalTrans = new AtomicLong(0L);
        listResult.forEach(e -> {
            var key = e.getTrans();
            long count = mapTrans.computeIfAbsent(key, k -> 0L) + e.getExports();
            totalTrans.addAndGet(e.getExports());
            mapTrans.put(key, count);

            key = e.getStatus();
            if (key.endsWith("DONE")) {
                count = mapStatuesSummary.computeIfAbsent(key, k -> 0L) + e.getExports();
                mapStatuesSummary.put(key, count);
            } else if (key.endsWith("ERROR") || key.endsWith("FAIL-KK")) {
                count = mapError.computeIfAbsent(key, k -> 0L) + e.getExports();
                mapError.put(key, count);
                var mapText = mapDetails.computeIfAbsent(key, k -> new LinkedHashMap<>());
                mapText.computeIfAbsent(e.getProgCode(), k -> new ArrayList<>()).add(e.getRequestType() + " số lượng: " + e.getExports() + " kênh: " + (StringUtils.hasText(e.getChannel()) ? e.getChannel() : " null"));
            } else if (key.endsWith("PROCESSING")) {
                count = mapProcessing.computeIfAbsent(key, k -> 0L) + e.getExports();
                mapProcessing.put(key, count);
                var mapText = mapDetails.computeIfAbsent(key, k -> new LinkedHashMap<>());
                mapText.computeIfAbsent(e.getProgCode(), k -> new ArrayList<>()).add(e.getRequestType() + " số lượng: " + e.getExports() + " kênh: " + (StringUtils.hasText(e.getChannel()) ? e.getChannel() : " null"));
            } else {
                count = mapUkn.computeIfAbsent(key, k -> 0L) + e.getExports();
                mapUkn.put(key, count);
                var mapText = mapDetails.computeIfAbsent(key, k -> new LinkedHashMap<>());
                mapText.computeIfAbsent(e.getProgCode(), k -> new ArrayList<>()).add(e.getRequestType() + " số lượng: " + e.getExports() + " kênh: " + (StringUtils.hasText(e.getChannel()) ? e.getChannel() : " null"));
            }

            key = e.getProgCode();
            count = mapReports.computeIfAbsent(key, k -> 0L) + e.getExports();
            mapReports.put(key, count);

        });

        long errorCounter = mapError.values().stream().mapToLong(e -> e).sum();
        long processingCounter = mapProcessing.values().stream().mapToLong(e -> e).sum();

        var messageReports = isAlamMode
                ? new StringBuffer(" <span style='color:red; font-weight: bold;'><b>QUÁ TẢI!!! Tổng yêu cầu: ").append(listResult.size()).append("</b></span>")
                : new StringBuffer("<b>Tổng yêu cầu: ").append(totalTrans.get()).append("</b>");
        if (!mapError.isEmpty()) {
            double errorRate = ((double) errorCounter / totalTrans.get()) * 100D;
            messageReports.append(" <span style='color:red; font-weight: bold;'>").append("> tỉ lệ lỗi").append(": ~").append(NumberUtils.formatDistance(errorRate))
                    .append("% (").append(errorCounter).append("/").append(totalTrans.get()).append(")</span>");
        } else {
            messageReports.append(" <span style='color:red; font-weight: bold;'>").append("> tỉ lệ lỗi").append(": ~").append(0)
                    .append("% (").append(0).append("/").append(totalTrans.get()).append(")</span>");
        }

        if (processingCounter > 0) {
            double errorRate = ((double) processingCounter / totalTrans.get()) * 100D;
            messageReports.append(" <span style='color:blue; font-weight: bold;'>").append("> tỉ lệ chờ").append(": ~").append(NumberUtils.formatDistance(errorRate))
                    .append("% (").append(processingCounter).append("/").append(totalTrans.get()).append(")</span>");
        }

        messageReports.append("</br>------------------------------------------</br><b>[ ");
        messageReports.append(mapTrans.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue()).collect(Collectors.joining(" | ")));
//        mapTrans.keySet((k,v)->messageReports.append(" | ").append(k).append(": ").append(v));
        messageReports.append(" ] /").append("errors").append(": ").append(errorCounter).append("</b>");

        messageReports.append("</br>------------------------------------------");
        messageReports.append("</br> Theo sản phẩm");
        mapReports.forEach((k, v) -> messageReports.append("</br>").append(k).append(": ").append(v));

        messageReports.append("</br>------------------------------------------");
        messageReports.append("</br> Trạng thái");
        mapStatuesSummary.forEach((k, v) -> messageReports.append("</br>").append(k).append(": ").append(v));
        if (!mapError.isEmpty()) {
            messageReports.append("</br>").append("ERRORS").append(": ").append(mapError.values().stream().mapToLong(e -> e).sum());
        }
        if (!mapProcessing.isEmpty()) {
            messageReports.append("</br>").append("PROCESSING").append(": ").append(mapProcessing.values().stream().mapToLong(e -> e).sum());
        }
        if (!mapUkn.isEmpty()) {
            messageReports.append("</br>").append("UNKNOWN").append(": ").append(mapUkn.values().stream().mapToLong(e -> e).sum());
        }
        messageReports.append("</br>------------------------------------------");

        if (!mapError.isEmpty()) {
            messageReports.append("</br></br>---------------------------------------------------------------");
            messageReports.append("</br> Trạng thái LỖI");
            mapError.forEach((k, v) -> {
                messageReports.append("</br>").append(k).append(" [").append(v).append("] diễn giải: ");
                var mapText = mapDetails.get(k);
                mapText.forEach((prod, details) -> {
                    messageReports.append("</br> => ").append(prod).append(" đối với: ").append(String.join("; ", details));
                });
                messageReports.append("</br>-------");
            });
        }
        if (!mapProcessing.isEmpty()) {
            messageReports.append("</br></br>---------------------------------------------------------------");
            messageReports.append("</br> Trạng thái PROCESSING");
            mapProcessing.forEach((k, v) -> {
                messageReports.append("</br>").append(k).append(" [").append(v).append("] diễn giải: ");
                var mapText = mapDetails.get(k);
                mapText.forEach((prod, details) -> {
                    messageReports.append("</br> => ").append(prod).append(" đối với: ").append(String.join("; ", details));
                });

                messageReports.append("</br>-------");
            });
        }
        if (!mapUkn.isEmpty()) {
            messageReports.append("</br></br>---------------------------------------------------------------");
            messageReports.append("</br> Trạng thái...");
            mapUkn.forEach((k, v) -> {
                messageReports.append("</br>").append(k).append(" [").append(v).append("] diễn giải: ");
                var mapText = mapDetails.get(k);
                mapText.forEach((prod, details) -> {
                    messageReports.append("</br> => ").append(prod).append(" đối với: ").append(String.join("; ", details));
                });
                messageReports.append("</br>-------");
            });
        }


        invoiceTask04EmailSender.sendHookInfoInvoiceTeamsChannel(
                "[invoice] Báo cáo phát hành hoá đơn VAT ngày: " + date,
                messageReports.toString());
        return OpesResponseDto.of(true);
    }

    public OpesResponseDto<?> exportInvoiceMinutes(Long requestId, Boolean willRemakeFile) {
        var requestAdjustment = invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(requestId).orElse(null);
        var request = invoiceRequestRepo.findById(requestId).orElse(null);

        if (requestAdjustment == null || request == null) return OpesResponseDto.of("requestId is not found");

        if (InvoiceTransactionType.isCancel(request.getInvoiceTransaction())) {
            var res = documentGeneratorService.generateCancelInvDocument(requestAdjustment, willRemakeFile);
            return OpesResponseDto.of(res);
        } else {
            var res = documentGeneratorService.generateModifiedInvDocument(requestAdjustment, willRemakeFile);
            return OpesResponseDto.of(res);
        }
    }

}
