package vn.com.opes.integration.invoice;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.microbase.payload.OpesResponseDto;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceClientService {

    @Value("${invoice.domain}")
    private String invoiceDomain;

    private final OpesRestService opesRestService;

//    public boolean invoiceExported(String polNo, String goodCode) {
//        Map<String, Object> queryParams = new HashMap<>();
//        queryParams.put("polNo", polNo);
//        if (StringUtils.hasText(goodCode)) queryParams.put("goodCode", goodCode);
//        var res = opesRestService.callGet(queryParams, invoiceDomain + "/api/invoice/exported", new ParameterizedTypeReference<OpesResponseDto<Boolean>>() {
//        });
//
//        if (res.isSuccess() && res.getContent() != null && res.getContent().booleanValue()) return true;
//        return false;
//    }
//
//    public List<InvoiceRequestDto> getLastOrgInvoice(String polNo, String goodCode) {
//        Map<String, Object> queryParams = new HashMap<>();
//        queryParams.put("polNo", polNo);
//        if (StringUtils.hasText(goodCode)) queryParams.put("goodCode", goodCode);
//        var res = opesRestService.callGet(queryParams, invoiceDomain + "/api/invoice/getLastOrgInvoice",
//                new ParameterizedTypeReference<OpesResponseDto<List<InvoiceRequestDto>>>() {
//        });
//
//        return res.getContent();
//    }
}
