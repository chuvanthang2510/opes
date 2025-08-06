package vn.com.opes.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "vpbank")
public class VpBankKeyProperties {
    private Map<String, Object> key;
}
