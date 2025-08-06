package vn.com.opes.integration.claims;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import vn.com.opes.integration.claims.dto.ClmPolicyDto;
import vn.com.opes.integration.restclient.service.OpesRestService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseBoolean;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.HashMap;


@Slf4j
@Service
public class ClaimClientService {
    @Autowired
    private OpesRestService opesRestService;

    @Autowired
    private ClaimProperties claimProperties;

    private String getUrl(String path){
        return String.format("%s%s",claimProperties.getHostBase(),path);
    }
    public OpesResponseDto<ClmPolicyDto> getClaimOnPolSumId(Long polSumId){
        var url = getUrl(claimProperties.getCheckPolClaim());
        return opesRestService.callGet(new HashMap<>(){{put("polSumId",polSumId);}}, url, new ParameterizedTypeReference<>() {
        });
    }

    public OpesResponseBoolean checkClaimOnPolSumId(Long polSumId){
        var response  = new OpesResponseBoolean();
        response.setContent(false);
        var claimResult = getClaimOnPolSumId(polSumId);
        if (response.isSuccess()){
            response.setContent(true);
            var result = claimResult.getContent();
            if (result != null){
                if (result.getPolUsedAmount() != null && result.getPolUsedAmount() > 0){
                    //
                    response.setContent(false);
                    response.setResponseConde(OpesStatusCode.CONSTRAINT_VIOLATION);
                    response.setMessage("policy has some claims");
                }
            }
        }
        else{
            response.setContent(false);
            response.setStatusCode(claimResult.getStatusCode());
            response.setMessage(claimResult.getMessage());
        }
        return response;
    }


}
