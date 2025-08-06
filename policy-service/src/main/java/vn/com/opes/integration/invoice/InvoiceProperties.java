package vn.com.opes.integration.invoice;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "invoices")
@Getter
@Setter
public class InvoiceProperties {
    private String hostBase;
    private String invoiceChecking;
    private String invoiceFind;
}
