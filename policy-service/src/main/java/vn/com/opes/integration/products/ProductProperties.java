package vn.com.opes.integration.products;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;



@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "products")
public class ProductProperties {
    private String hostBase;
    private String orderCarPremium;
}
