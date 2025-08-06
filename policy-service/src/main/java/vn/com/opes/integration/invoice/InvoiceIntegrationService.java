package vn.com.opes.integration.invoice;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import vn.com.opes.integration.invoice.dto.InvoiceDetailDto;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.microbase.payload.OpesResponseDto;

@Slf4j
@Service
public class InvoiceIntegrationService {
    @Autowired
    private OpesRestService opesRestService;

    @Autowired
    private InvoiceProperties invoiceProperties;

    @Autowired
    private HttpClientService httpClientService;


    private String urlInvoiceChecking() {
        return invoiceProperties.getHostBase() + invoiceProperties.getInvoiceChecking();
    }

    private String urlInvoiceFind() {
        return invoiceProperties.getHostBase() + invoiceProperties.getInvoiceFind();
    }

    public OpesResponseDto<InvoiceDetailDto> getInvoiceChecking(String polNo) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(urlInvoiceChecking())
                .queryParam("polNo", polNo)
                .queryParam("idNo", polNo);

        return opesRestService.callGet(null, builder.toUriString(), new ParameterizedTypeReference<>() {
        });
    }

//    public OpesResponseDto<InvoiceDetailDto> getInvoiceFind(String polNo, String progCode) {
//        UriComponentsBuilder builder = UriComponentsBuilder
//                .fromHttpUrl(urlInvoiceFind())
//                .queryParam("polNo", polNo)
//                .queryParam("progCode", progCode);
//
//        return opesRestService.callGet(null, builder.toUriString(), new ParameterizedTypeReference<>() {
//        });
//    }
}
