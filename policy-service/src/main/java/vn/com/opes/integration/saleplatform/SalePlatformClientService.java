package vn.com.opes.integration.saleplatform;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.integration.saleplatform.dto.OrganizationDto;
import vn.com.opes.integration.saleplatform.dto.UserDetailDto;
import vn.com.opes.microbase.payload.OpesResponseDto;


@Slf4j
@Service
public class SalePlatformClientService {
    public static final String OPES_INTERNAL_SERVICE_HEADER = "x-opes-inter-service";
    public static final String OPES_INTERNAL_CALLER_HEADER = "x-opes-inter-caller";
    public static final String OPES_INTERNAL_DOMAIN = "OPESD2C";
//    public static final String X_CUSTOMER_HEADER = "x-customer-id";

    @Value("${spring.application.name}")
    private String serviceName;

    @Autowired
    private SalePlatformProperties platformProperties;

    @Autowired
    private OpesRestService opesRestService;

    @Autowired
    private MonitoringServices monitoringServices;

    private MultiValueMap<String, String> defaultHeader() {
//        AuthDetail authentication = SecurityUtils.getAuthDetail();
//        var userId = authentication.getUserId();
        return new LinkedMultiValueMap<>() {{
//            add(X_CUSTOMER_HEADER, userId);
            add(OPES_INTERNAL_SERVICE_HEADER, serviceName);
            add(OPES_INTERNAL_CALLER_HEADER, OPES_INTERNAL_DOMAIN);
        }};
    }

    private String getUrl(String path) {
        return String.format("%s%s", platformProperties.getHostBase(), path);
    }

    public OpesResponseDto<OrganizationDto> getOrganizationById(String orgId) {
        var path = "/inter/direct/user/organization/info/by-id/" + orgId;
        return opesRestService.callGet(defaultHeader(), null, getUrl(path),
                new ParameterizedTypeReference<>() {
                }
        );
    }

    public OpesResponseDto<UserDetailDto> getStaffById(String staffId) {
        var path = "/inter/direct/user/staff/info/by-id/" + staffId;
        return opesRestService.callGet(defaultHeader(), null, getUrl(path),
                new ParameterizedTypeReference<>() {
                }
        );
    }


}
