package vn.com.opes.integration.payment;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "payments")
@Getter
@Setter
public class PaymentProperties {
    private String hostBase;
    private String releaseVaccWaitingPaymentApi;
    private String releaseVaccCompletePaymentApi;
    private String nextPaymentApi;
    private String setPaymentPolNoApi;
    private String increaseVirtualAccExp;
}
