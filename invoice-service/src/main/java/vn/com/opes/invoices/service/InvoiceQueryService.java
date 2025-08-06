package vn.com.opes.invoices.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.costs.InvoiceTransactionType;
import vn.com.opes.invoices.dao.domain.InvoiceRequestAdjustment;
import vn.com.opes.invoices.dao.repos.*;
import vn.com.opes.invoices.dto.InvoiceCheckingResultDto;
import vn.com.opes.invoices.dto.InvoiceRequestDto;
import vn.com.opes.invoices.dto.PaymentBuyerDto;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@Service
@AllArgsConstructor
public class InvoiceQueryService {

    private final CacheInvoices cacheInvoices;
    private final InvoiceRequestRepo invoiceRequestRepo;
    private final InvoiceRequestExportRepo invoiceRequestExportRepo;
    private final InvoiceRequestErrorRepo invoiceRequestErrorRepo;
    private final InvoiceRequestAdjustmentRepo invoiceRequestAdjustmentRepo;
    private final InvoicePoliciesService invoicePoliciesService;
    private final InvoiceV1ClientService invoiceV1ClientService;
    private final PaymentBuyerRepo paymentBuyerRepo;


    private InvoiceCheckingResultDto checkPolicyCanBeExport(String polNo) {
        var invoiceCheckingResult = new InvoiceCheckingResultDto();
        var result = invoicePoliciesService.extractInvoiceRequest(null, polNo, null, null);

        Boolean canExport = false;

        if (result.getContent() != null) {
            var extractedData = result.getContent().stream().map(item -> {
                var details = item.getDetails();

                item.setDetails(details);
                return item;
            }).collect(Collectors.toList());
            invoiceCheckingResult.setPayments(extractedData);
        }

        invoiceCheckingResult.setCanExport(canExport);
        return invoiceCheckingResult;
    }


    public OpesResponseDto<?> getInvoiceDataToExport(String polNo, String idNo, String phone, String taxCode) {
        var opesResponseDto = new OpesResponseDto<>();
        var listInvoices = getInvoiceByPolNo(polNo, true);

//        var existed = checkPolicyExist(polNo, idNo, phone, taxCode);
        if (listInvoices.isEmpty()) {
            if (polNo.startsWith("PL-")) {
                return invoiceV1ClientService.getInvoiceDataToExportCore(polNo);
            }

            var result = invoiceV1ClientService.getInvoiceDataToExport(polNo, idNo, phone, taxCode);
            if (result.isSuccess() && result.getContent() != null) {
                if (result.getContent().getPayments() != null && !result.getContent().getPayments().isEmpty()) {
                    for (var pay : result.getContent().getPayments()) {
                        if (pay.getDetails() != null) {
                            for (var detail : pay.getDetails()) {
                                if (StringUtils.hasText(detail.getGoodCode()) && cacheInvoices.getProgByProgCode(detail.getProgCode()) != null) {
                                    result.getContent().setCanExport(false);
                                }
                            }
                        }
                    }
                }
            }
            return result;
        }

//        InvoiceCheckingResultDto
        InvoiceCheckingResultDto invoiceCheckingResult = checkPolicyCanBeExport(polNo);
        invoiceCheckingResult.setCanExport(false);
        invoiceCheckingResult.setExited(true);
        invoiceCheckingResult.setInvoiceRequests(listInvoices);
        opesResponseDto.setContent(invoiceCheckingResult);
        return opesResponseDto;
    }


    public OpesResponseDto<Boolean> checkExportingStatus(String polNo, String goodCode) {
        return StringUtils.hasText(goodCode)
                ? invoiceRequestRepo.findOneByInvoiceGoodCode(goodCode).map(invoiceRequest -> new OpesResponseDto(true)).orElse(new OpesResponseDto(false))
                : invoiceRequestRepo.findOneByInvoiceGoodCode(polNo).map(invoiceRequest -> new OpesResponseDto(true)).orElse(new OpesResponseDto(false));
    }

    public OpesResponseDto logError(String polNo, String goodCode) {
        return invoiceRequestErrorRepo.findByGoodCodeOrPolNo(StringUtils.hasText(goodCode) ? goodCode : polNo)
                .map(v -> new OpesResponseDto<>(v))
                .orElse(null);
    }


    private List<InvoiceRequestDto> getInvoiceByPolNo(String polNo, boolean isFlat) {
        var originalInvoice = getOriginalInvoiceByPolNo(polNo);
        if (originalInvoice == null) {
            return List.of();
        }
        var listResult = new ArrayList<InvoiceRequestDto>();
        var mapper = new HashMap<Long, InvoiceRequestAdjustment>();
        var listAdjustIds = invoiceRequestAdjustmentRepo
                .findAllByExportGoodCodeOrderById(originalInvoice.getInvoiceGoodCode()).stream()
                .map(e -> {
                    mapper.put(e.getAdjustRequestId(), e);
                    return e.getAdjustRequestId();
                }).collect(Collectors.toList());
        if (!listAdjustIds.isEmpty()) {
            listResult.addAll(
                    invoiceRequestRepo.findAllById(listAdjustIds)
                            .stream().map(e -> {
                                var object = new InvoiceRequestDto(e, true);
                                if (mapper.containsKey(e.getId())) {
                                    object.setAdjustMinutesFile(mapper.get(e.getId()).getAdjustMinutesFile());
                                }
                                return object;
                            }).collect(Collectors.toList())
            );
        }

        originalInvoice.setPaymentBuyer(Optional.ofNullable(paymentBuyerRepo.findOneByRequestId(originalInvoice.getId()))
                .map(PaymentBuyerDto::new)
                .orElse(null)
        );

        if (isFlat) {
            listResult.add(0, originalInvoice);
            return listResult;
        } else {
            originalInvoice.setAdjustments(listResult);
            return List.of(originalInvoice);
        }
    }

    public OpesResponseDto<?> getAllExportInvoice(String polNo, boolean isFlat) {
        var response = new OpesResponseDto<>();
        var originalInvoice = getInvoiceByPolNo(polNo, isFlat);
        if (originalInvoice.isEmpty()) {
            response.setResponseConde(OpesStatusCode.NOT_FOUND);
            response.setAddMessage("not found export invoice with polNo: " + polNo);
            return response;
        } else {
            response.setContent(originalInvoice);
        }
        return response;
    }


    public OpesResponseDto<InvoiceRequestDto> getAllExportInvoiceByGoodCode(String goodCode) {
        OpesResponseDto<InvoiceRequestDto> response = new OpesResponseDto<>();
        var result = getOriginalInvoiceByGoodCode(goodCode);
        if (result == null) {
            result = getOriginFromAdjustInvoiceByGoodCode(goodCode);
        }

        if (result == null) {
            response.setResponseConde(OpesStatusCode.NOT_FOUND);
            response.setAddMessage("not found export invoice with goodCode: " + goodCode);
            return response;
        } else {
            response.setContent(result);
            var mapper = new HashMap<Long, InvoiceRequestAdjustment>();
            var listAdjustIds = invoiceRequestAdjustmentRepo
                    .findAllByExportGoodCodeOrderById(result.getInvoiceGoodCode()).stream()
                    .map(e -> {
                        mapper.put(e.getAdjustRequestId(), e);
                        return e.getAdjustRequestId();
                    }).collect(Collectors.toList());
            if (!listAdjustIds.isEmpty()) {
                result.setAdjustments(
                        invoiceRequestRepo.findAllById(listAdjustIds)
                                .stream().map(e -> {
                                    var object = new InvoiceRequestDto(e, true);
                                    if (mapper.containsKey(e.getId())) {
                                        object.setAdjustMinutesFile(mapper.get(e.getId()).getAdjustMinutesFile());
                                    }
                                    return object;
                                }).collect(Collectors.toList())
                );
            }
        }
        return response;
    }

    public OpesResponseDto<InvoiceRequestDto> getLastOrgInvoice(String polNo) {
        OpesResponseDto<InvoiceRequestDto> response = new OpesResponseDto<>();
        var result = getOriginalInvoiceByPolNo(polNo);
        if (result == null) {
            response.setResponseConde(OpesStatusCode.NOT_FOUND);
            response.setAddMessage("not found export invoice with polNo: " + polNo);
            return response;
        } else {

            var listAdjustIds = invoiceRequestAdjustmentRepo
                    .findAllByExportGoodCodeOrderByIdDesc(result.getInvoiceGoodCode()).stream()
                    .map(InvoiceRequestAdjustment::getAdjustRequestId).collect(Collectors.toList());

            if (!listAdjustIds.isEmpty()) {
                result = invoiceRequestRepo.findById(listAdjustIds.get(0)).map(e -> new InvoiceRequestDto(e, true)).orElse(result);
            }
            response.setContent(result);
        }
        return response;
    }


    private InvoiceRequestDto getOriginalInvoiceByPolNo(String polNo) {
        if (StringUtils.hasText(polNo)) {
            var checkRequestIds = invoiceRequestExportRepo.findOneByPolNo(polNo);
            if (checkRequestIds.isPresent()) {
                var invoiceRequestExport = checkRequestIds.get();
                return invoiceRequestRepo.findById(
                                invoiceRequestExport.getRequestId()
                        ).map(inv -> {
                            var obj = new InvoiceRequestDto(inv, invoiceRequestExport, true);
                            obj.setPolNo(polNo);
                            return obj;
                        })
                        .orElse(null);

            }

        }
        return null;
    }


    private InvoiceRequestDto getOriginalInvoiceByGoodCode(String goodCode) {
        if (StringUtils.hasText(goodCode)) {
            var checkRequestIds = invoiceRequestExportRepo.findOneByInvoiceGoodCode(goodCode);
            if (!checkRequestIds.isEmpty()) {

                var invoiceRequestExport = checkRequestIds.get(0);
                return invoiceRequestRepo.findById(
                                invoiceRequestExport.getRequestId()
                        ).map(inv -> {
                            var obj = new InvoiceRequestDto(inv, invoiceRequestExport, true);
                            obj.setPolNo(invoiceRequestExport.getPolNo());
                            return obj;
                        })
                        .orElse(null);

            }

        }
        return null;
    }


    private InvoiceRequestDto getOriginFromAdjustInvoiceByGoodCode(String goodCode) {
        if (StringUtils.hasText(goodCode)) {
            var checkRequestIds = invoiceRequestAdjustmentRepo.findAllByAdjustGoodCodeOrderById(goodCode);
            if (!checkRequestIds.isEmpty()) {
                var invoiceRequestAdjustment = checkRequestIds.get(0);
                return getOriginalInvoiceByGoodCode(invoiceRequestAdjustment.getExportGoodCode());
            }

        }
        return null;
    }

    private PageRequest paging() {
        return PageRequest.of(0, 200);
    }

    public OpesResponseDto<List<InvoiceRequestDto>> getOriginExportInvoiceByTaxCode(String taxCode) {
        List<InvoiceRequestDto> invoiceRequestList =
                invoiceRequestRepo.findAllByInvoiceTaxCodeAndInvoiceTransactionOrderByIdDesc(taxCode, InvoiceTransactionType.export, paging())
                        .stream().map(e -> new InvoiceRequestDto(e, false))
                        .collect(Collectors.toList());
        return OpesResponseDto.of(invoiceRequestList);
    }

    public OpesResponseDto<List<InvoiceRequestDto>> getOriginExportInvoice(String polNo) {
        List<InvoiceRequestDto> invoiceRequestList = new ArrayList<>();
        if (StringUtils.hasText(polNo)) {
            var checkRequestIds = invoiceRequestExportRepo.findOneByPolNo(polNo);
            checkRequestIds.ifPresent(
                    invoiceRequestExport -> invoiceRequestList.addAll(invoiceRequestRepo.findById(invoiceRequestExport.getRequestId())
                            .stream()
                            .filter(inv -> InvoiceTransactionType.isExport(inv.getInvoiceTransaction()))
                            .map(inv -> new InvoiceRequestDto(inv, invoiceRequestExport, true))
                            .collect(Collectors.toList())
                    ));
        }

        return OpesResponseDto.of(invoiceRequestList);

    }
}
