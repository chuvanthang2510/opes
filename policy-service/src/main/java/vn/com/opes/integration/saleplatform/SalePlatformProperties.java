package vn.com.opes.integration.saleplatform;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "saleplatform")
@Getter
@Setter
public class SalePlatformProperties {
    private String hostBase;
}
