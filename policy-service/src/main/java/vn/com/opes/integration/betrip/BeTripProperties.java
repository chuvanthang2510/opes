package vn.com.opes.integration.betrip;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "betrip")
public class BeTripProperties {
    private String hostBase;
    private String beTripPolicy;
}
