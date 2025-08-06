package vn.com.opes.integration.microseabank;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "microseabank")
@Getter
@Setter
public class MicroSeabankProperties {
    private String hostBase;
}
