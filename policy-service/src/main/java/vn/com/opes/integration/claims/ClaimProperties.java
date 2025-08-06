package vn.com.opes.integration.claims;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "claims")
public class ClaimProperties {
    private String hostBase;
    private String checkPolClaim;
}
