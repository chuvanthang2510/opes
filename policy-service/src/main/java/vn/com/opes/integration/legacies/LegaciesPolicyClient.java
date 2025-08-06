package vn.com.opes.integration.legacies;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.integration.restclient.service.HttpClientService;

import vn.com.opes.microbase.payload.OpesResponseDto;
import vn.com.opes.policies.com.ConvertComponent;
import vn.com.opes.policies.dao.cache.config.ConfigLegacyConvertorCache;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class LegaciesPolicyClient {

    @Autowired
    private LegaciesProperties legaciesProperties;

    @Autowired
    private HttpClientService httpClientService;

    @Autowired
    private ConfigLegacyConvertorCache configLegacyConvertorCache;


    public OpesResponseDto getPolicyByPolNo(String polNo) {
        OpesResponseDto result = null;
        if (legaciesProperties.getPolicies() != null && !legaciesProperties.getPolicies().isEmpty()) {
            for (var prop : legaciesProperties.getPolicies()) {
                if (prop.getOpesResponseDto() != null && prop.getOpesResponseDto()) {
                    log.info("there are no legacies service opesResponseDto: true with polNo: {}", polNo);
                } else {
                    result = getPolicyWithOutOpesResponseDto(prop, polNo);
                }

                if (result != null) {
                    break;
                }
            }
        } else {
            log.info("there are no legacies service with polNo: {}", polNo);
        }
        return result;
    }

    private OpesResponseDto getPolicyWithOutOpesResponseDto(LegacyPolicyProperties policyProperties, String polNo) {
        var response = new OpesResponseDto<Map>();
        try {
            ResponseEntity<HashMap> resp = httpClientService.callGet(new HashMap<>() {{
                put(policyProperties.getParamName(), polNo);
            }}, policyProperties.getDetailByPolNo(), HashMap.class);

            var mapper = configLegacyConvertorCache.getAllLegacyNameConvertor();

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null && !resp.getBody().isEmpty()) {
                var legacy = resp.getBody();
                response.setContent(ConvertComponent.makeCamelJson(legacy, mapper));
            } else {
                response.setStatusCode(OpesStatusCode.CONSTRAINT_VIOLATION.getCode());
                response.setMessage("http status code:" + resp.getStatusCodeValue());
            }
            return response;
        } catch (Exception ex) {
            response.setStatusCode(OpesStatusCode.SERVER_ERROR.getCode());
            response.setMessage(ex.getMessage());
        }

        return response;
    }

}
