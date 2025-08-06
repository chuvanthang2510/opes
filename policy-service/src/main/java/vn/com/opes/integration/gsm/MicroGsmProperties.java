package vn.com.opes.integration.gsm;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "microgsm")
@Getter
@Setter
public class MicroGsmProperties {
    private String hostBase;
    private String hostBaseOld;
}
