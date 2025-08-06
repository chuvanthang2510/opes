package vn.com.opes.integration.microseabank;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.microbase.payload.OpesResponse;
import vn.com.opes.policies.dao.dto.listing.ListDataDto;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;


@Slf4j
@Service
public class MicroSeabankClientService {
    public static final String OPES_INTERNAL_SERVICE_HEADER = "x-opes-inter-service";
    public static final String OPES_INTERNAL_CALLER_HEADER = "x-opes-inter-caller";
    public static final String OPES_INTERNAL_DOMAIN = "OPES_SEABANK";

    @Value("${spring.application.name}")
    private String serviceName;

    @Autowired
    private MicroSeabankProperties platformProperties;

    @Autowired
    private OpesRestService opesRestService;

    @Autowired
    private MonitoringServices monitoringServices;

    private MultiValueMap<String, String> defaultHeader() {
        return new LinkedMultiValueMap<>() {{
            add(OPES_INTERNAL_SERVICE_HEADER, serviceName);
            add(OPES_INTERNAL_CALLER_HEADER, OPES_INTERNAL_DOMAIN);
        }};
    }

    private String getUrl(String path){
        return String.format("%s%s",platformProperties.getHostBase(),path);
    }

    public OpesResponse<?> getDetailsPolicyByPolSumIdsIn(List<Long> sumIds, String selecting, String append){
        var path = String.format("/internal/policy/details/ids/%s/%s", "policies", sumIds.stream().map(String::valueOf).collect(Collectors.joining(","))) ;
        var queryParams = new HashMap<String, Object>();
        if(StringUtils.hasText(selecting)) {
            queryParams.put("selecting", selecting);
        }
        if(StringUtils.hasText(append)) {
            queryParams.put("append", append);
        }
        return opesRestService.callGet(defaultHeader(), queryParams, getUrl(path), new ParameterizedTypeReference<>() {});
    }

    public OpesResponse<?> getDetailsPolicyByPolNosIn(List<String> polNos, String selecting, String append){
        var path = String.format("/internal/policy/details/pol-no/%s/%s", "policies", polNos.stream().map(String::valueOf).collect(Collectors.joining(","))) ;
        var queryParams = new HashMap<String, Object>();
        if(StringUtils.hasText(selecting)) {
            queryParams.put("selecting", selecting);
        }
        if(StringUtils.hasText(append)) {
            queryParams.put("append", append);
        }
        return opesRestService.callGet(defaultHeader(), queryParams, getUrl(path), new ParameterizedTypeReference<>() {});
    }

    public OpesResponse<ListDataDto> getPolicyByQuery(String selecting, String query, String orderBy, Integer pageIdx, Integer pageSize){
        var path = String.format("/internal/policy/program/%s/%d/%d", "policies", pageIdx, pageSize) ;
        var queryParams = new HashMap<String, Object>();
        if(StringUtils.hasText(selecting)) {
            queryParams.put("selecting", selecting);
        }
        if(StringUtils.hasText(query)) {
            queryParams.put("query", query);
        }
        if(StringUtils.hasText(orderBy)) {
            queryParams.put("orderBy", orderBy);
        }
        return opesRestService.callGet(defaultHeader(), queryParams, getUrl(path), new ParameterizedTypeReference<>() {});
    }


}
