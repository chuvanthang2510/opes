package vn.com.opes.integration.legacies;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "opes.legacies")
public class LegaciesProperties {
    private List<LegacyPolicyProperties> policies;
}
