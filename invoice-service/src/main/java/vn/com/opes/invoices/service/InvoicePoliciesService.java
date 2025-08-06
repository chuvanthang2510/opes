package vn.com.opes.invoices.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.UnknownHttpStatusCodeException;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.dao.repos.InvoiceCoreDetailRepo;
import vn.com.opes.invoices.dao.repos.InvoiceRequestRepo;
import vn.com.opes.invoices.dto.*;
import vn.com.opes.invoices.kafka.KafkaInvoiceProducer;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.io.BufferedReader;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InvoicePoliciesService {

    @Value("${services.policy.host}")
    private String host;


    @Autowired
    private KafkaInvoiceProducer kafkaInvoiceProducer;

    @Autowired
    private HttpClientService httpClientService;

    public List<ProgramDetailDto> getProgramList() {
        String requestUrl = host + "/mgr/programs/list";

        try {
            ResponseEntity<OpesResponseDto<List<ProgramDetailDto>>> responseEntity =
                    httpClientService.callGet(requestUrl, new ParameterizedTypeReference<>() {
                    });
            OpesResponseDto<List<ProgramDetailDto>> body = responseEntity.getBody();
            if (body == null || body.getContent() == null)
                return null;
            if (body.getContent().isEmpty())
                return null;

            return body.getContent();
        } catch (HttpServerErrorException | HttpClientErrorException | UnknownHttpStatusCodeException ex) {
            log.error("ERROR", ex);
            return null;
        }
    }

    @Autowired
    private InvoiceRequestRepo invoiceRequestRepo;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CacheInvoices cacheInvoices;

//    public List<PolicyDetailDto> getPolicyDetail(String progCode, List<String> polIds) {
//        String url = String.format("%s/api/listing/details/ids/%s/%s/%s", host, "invoice-service", progCode, String.join(",", polIds));
//        Map<String, Object> query = new HashMap<>() {{
////            put("query", String.format("$polBookingId:='%s';", bookingId));
////            put("append", "$polDeliveryPlace;$polCheckChanges;$polDeliveryImages;");
//        }};
//
//        try {
//            ResponseEntity<OpesResponseDto<List<PolicyDetailDto>>> responseEntity =
//                    httpClientService.callGet(query, url, new ParameterizedTypeReference<>() {});
//            OpesResponseDto<List<PolicyDetailDto>> body = responseEntity.getBody();
//            if (body == null || body.getContent() == null)
//                return null;
//            if (body.getContent().isEmpty())
//                return null;
//
//            return body.getContent();
//        } catch (HttpServerErrorException | HttpClientErrorException | UnknownHttpStatusCodeException ex) {
//            log.error("ERROR",ex);
//            return null;
//        }
//    }

    public OpesResponseDto<Boolean> markExportInvoiceError(String goodCode, String errorMessage){
        return markExportInvoiceError(goodCode,null, errorMessage);
    }
    public OpesResponseDto<Boolean> markExportInvoiceError(String goodCode, String polNo, String errorMessage){
        Map<String, Object> query = null;
        String url = String.format("%s/mgr/invoice/extract-error/invoice-service", host);
        if(StringUtils.hasText(goodCode)){
            // get info from policies service
            query = new HashMap<>() {{
                put("goodCode", goodCode);
            }};
        }
        else if (StringUtils.hasText(polNo)){
            // get info from policies service
            query = new HashMap<>() {{
                put("polNo", polNo);
            }};
        }
        else{
            var response = new OpesResponseDto<Boolean>();
            response.setResponseConde(OpesStatusCode.BIND_ERROR);
            return response;
        }

        query.put("errorMessage",errorMessage);

        try{
            kafkaInvoiceProducer.sendInvoiceError(goodCode,polNo,errorMessage);
        }
        catch (Exception ex){
            log.error("ERROR {}kf: {}",errorMessage,ex.getMessage(),ex);
        }



        try {


            ResponseEntity<OpesResponseDto<Boolean>> responseEntity =
                    httpClientService.callGet(query, url, new ParameterizedTypeReference<>() {
                    });
            return responseEntity.getBody();
        }
        catch (Exception ex){
            log.error("ERROR",ex);
            var response = new OpesResponseDto<Boolean>();
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
            return response;
        }
    }

    OpesResponseDto<List<InvoiceExportDto>> extractInvoiceRequest(String goodCode, String polNo, String invoiceRequestType, Long changeId) {
        Map<String, Object> query = new HashMap<>();
        String url = String.format("%s/mgr/invoice/extract-data/list/invoice-service", host);

        if (StringUtils.hasText(goodCode)) query.put("goodCode", goodCode);
        if (StringUtils.hasText(polNo)) query.put("polNo", polNo);
        if (StringUtils.hasText(invoiceRequestType)) query.put("invoiceRequestType", invoiceRequestType);
        if (changeId != null) query.put("changeId", changeId);

        try {
            ResponseEntity<OpesResponseDto<List<InvoiceExportDto>>> responseEntity =
                    httpClientService.callGet(query, url, new ParameterizedTypeReference<>() {
                    });
            return responseEntity.getBody();
        } catch (Exception ex) {
            log.error("ERROR", ex);
            var response = new OpesResponseDto();
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
            return response;
        }

    }
    @Autowired
    private InvoiceCoreDetailRepo invoiceCoreDetailRepo;

    public List<String> getAttachedDocument(String polNo, String goodCode, Long policyChangedId) {
        Map<String, Object> query = new HashMap<>();
        String url = String.format("%s/mgr/invoice/attached-document", host);

        if (StringUtils.hasText(polNo)) query.put("polNo", polNo);
        if (StringUtils.hasText(goodCode)) query.put("goodCode", goodCode);
        if (policyChangedId != null) query.put("changedId", policyChangedId);

        try {
            ResponseEntity<OpesResponseDto<List<String>>> responseEntity =
                    httpClientService.callGet(query, url, new ParameterizedTypeReference<OpesResponseDto<List<String>>>() {
                    });
            return responseEntity.getBody().getContent();
        } catch (Exception ex) {
            log.error("ERROR", ex);
            var response = new OpesResponseDto();
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
            return null;
        }

    }

    OpesResponseDto<List> getPolDetailByPolNo(String polNo) {
        Map<String, Object> query = null;
        String url = String.format("%s/api/listing/details/pol-no/invoice-service/%s", host, polNo);

        if (!StringUtils.hasText(polNo)) {
            var response = new OpesResponseDto();
            response.setResponseConde(OpesStatusCode.BIND_ERROR);
            return response;
        }

        try {
            ResponseEntity<OpesResponseDto> responseEntity =
                    httpClientService.callGet(query, url, new ParameterizedTypeReference<>() {
                    });
            return responseEntity.getBody();
        } catch (Exception ex) {
            log.error("ERROR", ex);
            var response = new OpesResponseDto();
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
            return response;
        }

    }


    OpesResponseDto<Boolean> checkInvoiceCanBeExport(String polNo, String goodCode) {
        String url = String.format("%s/mgr/invoice/can-export/invoice-service", host);
        Map<String, Object> query = new HashMap<>();

        if (StringUtils.hasText(goodCode)) {
            query.put("goodCode", goodCode);
        }

        if (StringUtils.hasText(polNo)) {
            query.put("polNo", polNo);
        }
        else{
            OpesResponseDto<Boolean> body = new OpesResponseDto<>();
            body.setResponseConde(OpesStatusCode.SERVER_ERROR);
            body.appendMessage("no polNo no goodCode is not allowed");
            return body;
        }

        try {
            ResponseEntity<OpesResponseDto<Boolean>> responseEntity =
                    httpClientService.callGet(query, url, new ParameterizedTypeReference<>() {
                    });
            OpesResponseDto<Boolean> body = responseEntity.getBody();
            return body;
        } catch (HttpServerErrorException | HttpClientErrorException | UnknownHttpStatusCodeException ex) {
            log.error("ERROR", ex);
            OpesResponseDto<Boolean> body = new OpesResponseDto<>();
            body.setResponseConde(OpesStatusCode.SERVER_ERROR);
            return body;
        }
    }


    OpesResponseDto<List<PolicyDetailDto>> listPolicyDetailsByPolNo(String polNo) {
        String url = String.format("%s/api/listing/details/pol-no/invoice-service/%s", host, polNo);
        try {
            ResponseEntity<OpesResponseDto<List<PolicyDetailDto>>> responseEntity =
                    httpClientService.callGet(url, new ParameterizedTypeReference<>() {
                    });
            return responseEntity.getBody();
        } catch (Exception ex) {
            log.error("ERROR", ex);
            var response = new OpesResponseDto();
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
            return response;
        }
    }

    OpesResponseDto<PaymentDetailDto> getPaymentOrderDetail(String goodCode) {
        String url = String.format("%s/mgr/payment/orders/details/invoice-service/%s", host, goodCode);
        try {
            ResponseEntity<OpesResponseDto<PaymentDetailDto>> responseEntity =
                    httpClientService.callGet(url, new ParameterizedTypeReference<>() {
                    });
            return responseEntity.getBody();
        } catch (Exception ex) {
            log.error("ERROR", ex);
            var response = new OpesResponseDto();
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
            return response;
        }
    }

//
//    List<LegacyPolicyDto> getPolicyDataExcludePoliciesService(String polNo) {
//        var listClob = invoiceRequestRepo.getLegacyPolicyInfo(polNo);
//
//        var mapped = listClob.stream().map(clob -> {
//            try {
//                BufferedReader stringReader = new BufferedReader(
//                        clob.getCharacterStream());
//
//                String singleLine = null;
//                StringBuffer strBuff = new StringBuffer();
//                while ((singleLine = stringReader.readLine()) != null) {
//                    strBuff.append(singleLine);
//                }
//
//                return objectMapper.readValue(strBuff.toString(), LegacyPolicyDto.class);
//            } catch (Exception e) {
//                log.error(e.getMessage());
//            }
//            return null;
//        });
//
//        return mapped.filter(Objects::nonNull).collect(Collectors.toList());
//    }

//
//    public List<InvoiceExportDto> convertListLegacyPolicyToListInvoiceExport(List<LegacyPolicyDto> listLegacyPolicy) {
//        return listLegacyPolicy.stream().map(item -> {
//            var foundProgItem = cacheInvoices.getProgByProgCode(item.product_code);
//
//            var invoiceExport = new InvoiceExportDto();
//            invoiceExport.setChannel(item.getProduct_code());
//            invoiceExport.setGoodCode(item.getPol_no());
//            invoiceExport.setReceiptDate(item.getEffective_date());
//            invoiceExport.setDiscountAmount(item.getDiscount());
//            invoiceExport.setChargeAmount(item.getInsurance_fee());
//            invoiceExport.setTotalAmount(item.getInsurance_fee());
//
//
//            var detail = new InvoiceExportDetailDto();
//            detail.setPolNo(item.getPol_no());
//            if (foundProgItem != null) {
//                detail.setProgName(foundProgItem.getCommName());
//            }
//            detail.setPolEffectiveDate(item.getEffective_date());
//            detail.setPolExpireDate(item.getExpire_date());
//            detail.setProgCode(item.getProduct_code());
//
//            var paymentDetail = new PaymentDetailDto();
//            paymentDetail.setPolTotalFee(item.getInsurance_fee());
//            paymentDetail.setChargeAmount(item.getInsurance_fee());
//            paymentDetail.setFinalChargeAmount(item.getInsurance_fee());
//            paymentDetail.setDiscountAmount(item.getDiscount());
//            paymentDetail.setAmount(item.getInsurance_fee());
//
//            detail.setPaymentDetail(paymentDetail);
//
//            var arrayList = new ArrayList<InvoiceExportDetailDto>();
//            arrayList.add(detail);
//            invoiceExport.setDetails(arrayList);
//
//            return invoiceExport;
//        }).collect(Collectors.toList());
//    }


    OpesResponseDto<PolTerminateReason> getTerminateParam() {
        Map<String, Object> query = new HashMap<>();
        String url = String.format("%s/mgr/programs/cparams", host);
        query.put("filters", "$polTerminateReason;");
        try {
            ResponseEntity<OpesResponseDto<PolTerminateReason>> responseEntity =
                    httpClientService.callGet(query, url, new ParameterizedTypeReference<OpesResponseDto<PolTerminateReason>>() {
                    });
            return responseEntity.getBody();
        } catch (Exception ex) {
            log.error("ERROR", ex);
            var response = new OpesResponseDto();
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
            return response;
        }

    }
}
