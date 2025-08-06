package vn.com.opes.invoices.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.invoices.dto.InditCalbackInvoiceUrlDto;
import vn.com.opes.invoices.dto.InvoiceCoreExportDto;
import vn.com.opes.invoices.dto.PaymentDetailDto;
import vn.com.opes.invoices.events.InvoiceRequestEvent;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.time.Instant;

@Slf4j
@Service
public class InvoiceOdinService {
    @Value("${services.odin.host}")
    private String host;
    @Autowired
    private HttpClientService httpClientService;


    public OpesResponseDto<Boolean> calbackInvoiceUrl(InditCalbackInvoiceUrlDto req) {
        String url = String.format("%s/idit/dispatch/invoice/export/calback", host);
        var response = new OpesResponseDto();
        response.setContent(Boolean.FALSE);
        try {
            ResponseEntity<OpesResponseDto> responseEntity =
                    httpClientService.callPostJson( url, req, OpesResponseDto.class);
            if(responseEntity != null && responseEntity.getBody() != null && responseEntity.getBody().isSuccess()){
                response = OpesResponseDto.of(Boolean.TRUE);

            }else{
                response.setStatusCode(responseEntity.getStatusCode().value());
                response.setMessage(responseEntity.getBody().getMessage());
            }
        } catch (Exception ex) {
            log.error("ERROR", ex);
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
        }
        return response;
    }

}
