package vn.com.opes.invoices.service;


import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.invoices.dto.*;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class InvoiceV1ClientService {
    @Value("${services.invoice_v1.host}")
    private String host;

    @Autowired
    private OpesRestService opesRestService;


    public OpesResponseDto<Object> customerRequestExportInvoiceCore(String polNo, PaymentBuyerDto paymentInvoice){
        return opesRestService.callPostJson(
                new HashMap<>(){{put("polNo",polNo);}},
                host + "/invoice/export/insert-info",
                paymentInvoice,
                new ParameterizedTypeReference<>() {}
        );
    }

    public OpesResponseDto<Object> customerRequestExportInvoiceLegacy(String polNo, PaymentBuyerDto paymentInvoice){
        return opesRestService.callPostJson(
                new HashMap<>(){{put("polNo",polNo);}},
                host + "/api/invoice/request",
                paymentInvoice,
                new ParameterizedTypeReference<>() {}
        );
    }


    public OpesResponseDto<Object> getInvoiceDataToExportCore(String polNo){
        Map<String, Object> queryParams = new HashMap<>();
        if (StringUtils.hasText(polNo)) queryParams.put("polNo", polNo);
        return opesRestService.callGet(queryParams, host + "/invoice/export/polNo",
                new ParameterizedTypeReference<>() {});
    }


    public OpesResponseDto<InvoiceCheckingResultDto> getInvoiceDataToExport(String polNo, String idNo, String phone, String taxCode){
        Map<String, Object> queryParams = new HashMap<>();
        if (StringUtils.hasText(polNo)) queryParams.put("polNo", polNo);
        if (StringUtils.hasText(idNo)) queryParams.put("idNo", idNo);
        if (StringUtils.hasText(phone)) queryParams.put("phone", phone);
        if (StringUtils.hasText(taxCode)) queryParams.put("taxCode", taxCode);
        return opesRestService.callGet(queryParams, host + "/api/invoice/checking",
                new ParameterizedTypeReference<>() {});
    }

    public OpesResponseDto<List<InvoiceRequestDto>> getLastOrgInvoice(String polNo, String goodCode){
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("polNo", polNo);
        if (StringUtils.hasText(goodCode)) queryParams.put("goodCode", goodCode);
        return opesRestService.callGet(queryParams, host + "/api/invoice/getLastOrgInvoice",
                new ParameterizedTypeReference<>() {});
    }

    public OpesResponseDto<SearchResultV1Dto> find(Integer pageIdx, Integer pageSize, SearchRequestDto search){
        Map<String, Object> queryParams = new HashMap<>();
        if (StringUtils.hasText(search.getPolNo())) queryParams.put("polNo", search.getPolNo());
        if (StringUtils.hasText(search.getGoodCode())) queryParams.put("goodCode", search.getGoodCode());
        if (StringUtils.hasText(search.getBuyerEmail())) queryParams.put("buyerEmail", search.getBuyerEmail());
        if (StringUtils.hasText(search.getBuyerName())) queryParams.put("buyerName", search.getBuyerName());
        if (StringUtils.hasText(search.getComName())) queryParams.put("comName", search.getComName());
        if (StringUtils.hasText(search.getTaxCode())) queryParams.put("taxCode", search.getTaxCode());
        if (StringUtils.hasText(search.getChannel())) queryParams.put("channel", search.getChannel());
        if (StringUtils.hasText(search.getInvoiceNo())) queryParams.put("invoiceNo", search.getInvoiceNo());
        if (StringUtils.hasText(search.getAccessCode())) queryParams.put("accessCode", search.getAccessCode());
        if (StringUtils.hasText(search.getStatus())) queryParams.put("status", search.getStatus());
        if (StringUtils.hasText(search.getFromDate())) queryParams.put("fromDate", search.getFromDate());
        if (StringUtils.hasText(search.getToDate())) queryParams.put("toDate", search.getToDate());
        return opesRestService.callGet(queryParams, host + "/mgr/search/find/"+pageIdx+"/"+pageSize,
                new ParameterizedTypeReference<>() {});
    }
}
