package vn.com.opes.integration.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.microbase.payload.OpesResponse;
import vn.com.opes.microbase.payload.OpesResponseBoolean;
import vn.com.opes.policies.dao.dto.pays.PolPaymentDto;
import vn.com.opes.policies.service.intercom.EventPublishingService;

import java.util.HashMap;

@Slf4j
@Service
public class PaymentIntegrationService {

    @Autowired
    private PaymentProperties paymentProperties;

    @Autowired
    private HttpClientService httpClientService;


    @Autowired
    private OpesRestService opesRestService;

    @Autowired
    private EventPublishingService eventPublishingService;


    private String urlReleaseVirtualAccountOfWaitingPayment(String goodCode) {
        return paymentProperties.getHostBase() + paymentProperties.getReleaseVaccWaitingPaymentApi() + goodCode;
    }

    private String urlReleaseVirtualAccountCompletePayment(String goodCode) {
        return paymentProperties.getHostBase() + paymentProperties.getReleaseVaccCompletePaymentApi() + goodCode;
    }


    private String urlNextPaymentProcess(String olderGoodCode) {
        return paymentProperties.getHostBase() + paymentProperties.getNextPaymentApi() + olderGoodCode;
    }

    public void pushNextPaymentProcess(String olderGoodCode, PolPaymentDto payment) {
        var result = opesRestService.callPostJson(
                urlNextPaymentProcess(olderGoodCode),
                payment,
                new ParameterizedTypeReference<OpesResponseBoolean>() {
                }
        );
    }

    public void releaseVirtualAccountWhenPaymentComplete(PolPaymentDto payment) {
        var releaseMessage = "System release payment virtual Account when success!";
        OpesResponseBoolean result = opesRestService.callDelete(
                new HashMap<>() {{
                    put("message", releaseMessage);
                }},
                urlReleaseVirtualAccountCompletePayment(payment.getGoodCode()),
                new ParameterizedTypeReference<>() {
                }
        );

        eventPublishingService.paymentVirtualAccountEvent(
                false,
                payment.getGoodCode(),
                payment.getVirtualAccount(),
                "VPBANK");
    }

    public OpesResponseBoolean releaseVirtualAccountOfWaitingPayment(String goodCode, String message) {
        return opesRestService.callDelete(
                new HashMap<>() {{
                    put("message", message);
                }},
                urlReleaseVirtualAccountOfWaitingPayment(goodCode),
                new ParameterizedTypeReference<>() {
                }
        );
    }


    public OpesResponseBoolean updatePaymentGoodCodePolNo(String goodCode, String refPolNos, PolPaymentDto paymentDto) {
        return opesRestService.callPostJson(
                new HashMap<>() {{
                    put("refPolNos", refPolNos);
                }},
                paymentProperties.getHostBase() + paymentProperties.getSetPaymentPolNoApi() + goodCode,
                paymentDto,
                new ParameterizedTypeReference<OpesResponseBoolean>() {
                }
        );
    }


    public OpesResponse increaseVirtualAccExp(String goodCode, Boolean increaseFromReceiptTime, Boolean isRenew) {
        var body = new HashMap<>() {{
            put("fromReceiptTime", increaseFromReceiptTime);
            put("isRenew", isRenew);
        }};
        var url = paymentProperties.getHostBase() + paymentProperties.getIncreaseVirtualAccExp() + goodCode;
        return httpClientService.callPostJson(
                url,
                body,
                new ParameterizedTypeReference<OpesResponse>() {
                }

        ).getBody();
    }
}
