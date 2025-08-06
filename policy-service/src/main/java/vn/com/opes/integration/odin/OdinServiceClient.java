package vn.com.opes.integration.odin;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.util.Pair;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.integration.utils.MapUtil;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.HashMap;
import java.util.Map;

@Service
public class OdinServiceClient {

    @Value("${opes.odin.host}")
    private String odinHostBase;

    @Value("${opes.odin.opesd2cpa}")
    private String opesd2cpa;

    @Value("${opes.odin.mafcpa}")
    private String mafcpa;
    @Autowired
    private HttpClientService httpClientService;
    private ResponseEntity<Object> callPostService(String url, Object entity, Map<String, Object> requestParameters){
        return httpClientService.callPostJson(requestParameters,url, entity, Object.class);
    }
    public OpesResponseDto<Pair<String,String>> synPolicyAndIssue(Object body, String progCode, String channel, String funcName, Long polSumId){
        var isOK = false;
        var counter = 0;
        var url = odinHostBase + ("PROG_OPES_PA".equals(progCode) ? opesd2cpa : mafcpa);

        var params = new HashMap<String, Object>(){{
            put("progCode",progCode);
            put("channel",channel);
            put("funcName",funcName);
            put("polSumId",polSumId);
        }};
        OpesResponseDto<Pair<String,String>> result = new OpesResponseDto<>();
        while (!isOK){
            var response = callPostService(url,body,params);
            if (response.getStatusCode().is2xxSuccessful()){
                if (response.getBody() instanceof Map){
                    var mapper = MapUtil.mapJsonVal("content", (Map) response.getBody());
                    var polNo = MapUtil.stringVal("externalID",mapper);
                    var fCode = MapUtil.stringVal("fCode",mapper);
                    isOK = mapper != null && StringUtils.hasText(polNo);
                    result.setResponseConde(OpesStatusCode.SUCCESS);
                    result.setContent(Pair.of(polNo,fCode));
                }
                else{
                    result.setResponseConde(OpesStatusCode.NOT_FOUND);
                }
            }
            else{
                counter++;
                result.setResponseConde(OpesStatusCode.NOT_FOUND);
                result.setMessage(response.getStatusCode().getReasonPhrase());
            }

            if (counter > 3){
                isOK = true;
            }

            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }


        return result;
    }
}
