package vn.com.opes.integration.betrip;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponse;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class BeTripClientService {

    @Autowired
    private BeTripProperties beTripProperties;

    @Autowired
    private OpesRestService opesRestService;

    public OpesResponse<List<Map<String, Object>>> getBeTripPolicyByPolNumber(List<String> polNumber) {
        try {
            var api = String.format("%s%s/%s", beTripProperties.getHostBase(), beTripProperties.getBeTripPolicy(), StringUtils.join(polNumber, ","));
            log.info("beTripPolicyByPolNumber Test Local");
            OpesResponse<List<Map<String, Object>>> resp = opesRestService.callGet(new HashMap<>() {{
            }}, api, new ParameterizedTypeReference<>() {
            });
            return resp;
        } catch (Exception ex) {
            log.error("getOrderSpec exception", ex);
            return OpesResponseDto.of(OpesStatusCode.NOT_READABLE, ex.getMessage());
        }
    }


}
