package vn.com.opes.policies.emb;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;
import vn.com.opes.configs.Constants;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.instance.monitoring.dto.AlertDto;
import vn.com.opes.integration.storage.StorageProperties;
import vn.com.opes.integration.storage.StorageClientService;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.policies.dao.cache.config.ConfigKeyValueCache;
import vn.com.opes.policies.dao.cache.logging.CacheLogging;
import vn.com.opes.policies.dao.cache.program.ProgApiFuncCache;
import vn.com.opes.policies.dao.dto.cache.logging.TraceLogDto;
import vn.com.opes.policies.dao.dto.cache.program.ProgApiFuncDto;
import vn.com.opes.policies.rest.payload.PolDtoResponse;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

@Slf4j
@Component
public class TracesLogging {

    @Autowired
    private CacheLogging cacheLogging;

    @Autowired
    private ProgApiFuncCache progApiFuncCache;

    @Autowired
    private Executor taskExecutor;

    @Autowired
    private ObjectMapper objectMapper;


    @Autowired
    private StorageProperties storageProperties;

    @Autowired
    private StorageClientService storageClientService;

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private ConfigKeyValueCache configKeyValueCache;



    public void policyRequestCommit(EmbContext context, PolDtoResponse response){
        taskExecutor.execute(() -> {
            ProgApiFuncDto progApiParams = progApiFuncCache.getApiFunc(context.getApiCode(), context.getFuncName());
            if (progApiParams != null && progApiParams.getLogFailureRequest() && response != null && !response.isSuccess()){
                var traceLog = new TraceLogDto(context, response);
                if (response.getContent() != null){
                    try {
                        traceLog.getResponse().setContent(objectMapper.writeValueAsString(response.getContent()));
                    } catch (JsonProcessingException e) {
                        e.printStackTrace();
                    }
                }

                if (context.request() != null){
                    try {
                        traceLog.getContext().setRequest(objectMapper.writeValueAsString(context.request()));
                    } catch (JsonProcessingException e) {
                        e.printStackTrace();
                    }
                }
                if (context.getModifier() != null){
                    try {
                        traceLog.getContext().setModifier(objectMapper.writeValueAsString(context.getModifier()));
                    } catch (JsonProcessingException e) {
                        e.printStackTrace();
                    }
                }
                traceLog.getContext().setWarring(context.warring());

                var size = cacheLogging.pushFailureRequest(traceLog);
                if (size > 1000){
                    sendRequestFailureReport();
                }
            }
        });
    }

    public void sendRequestFailureReport(){
        var list = cacheLogging.takeAllFailureRequest();
        if (list != null && !list.isEmpty()){
            var attachments = new ArrayList<String>();
            var mapping = new HashMap<String,List<TraceLogDto>>();
            list.forEach(e->{
                mapping.computeIfAbsent(e.getContext().getApiCode(),k -> new ArrayList<>()).add(e);
            });

            Path _tempDirectory = null;
            try {
                _tempDirectory = Files.createTempDirectory("exportJson");
                var preFixName = ""+ Instant.now().getEpochSecond();
                for(var entry : mapping.entrySet()){
                    File _file = File.createTempFile(entry.getKey()+"requestFailure"+preFixName, ".json", _tempDirectory.toFile());
                    objectMapper.writeValue(_file, entry.getValue());
                    String urlUpload = storageProperties.getUploadEndpoint() + "/drt/u/s/" + Strings.join(List.of("failures"), ',') + "/";
                    URI uri = UriComponentsBuilder.fromHttpUrl(urlUpload).path(entry.getKey()+"requestFailure"+preFixName+".json").build().toUri();
                    var uploadResult = storageClientService.uploadSingleFile(uri.toString(), _file.getAbsolutePath());

                    var fileUrl = storageProperties.getNFileEndpoint() + uploadResult.getPath();
                    attachments.add(fileUrl);
                }
                var alertObj = new AlertDto();
                alertObj.setSubject("request fail report");
                alertObj.setTo("the.nguyen@opes.com.vn");
                var mailTo = configKeyValueCache.getConfigKey(Constants.CONFIG_KEY_VALUE_REQUEST_FAILURE_ALERT, "MAIL_TO");
                if (mailTo != null && StringUtils.hasText(mailTo.getRawValue())) {
                    alertObj.setTo(mailTo.getRawValue());
                }
                var mailCC = configKeyValueCache.getConfigKey(Constants.CONFIG_KEY_VALUE_REQUEST_FAILURE_ALERT, "MAIL_CC");
                if (mailCC != null && StringUtils.hasText(mailCC.getRawValue())) {
                    alertObj.setCc(mailCC.getRawValue());
                }
                alertObj.setContent("DS file loi: </br>"+String.join("</br>",attachments));
                monitoringServices.sendReport(alertObj);
            } catch (IOException e) {
                log.error(e.getMessage(),e);
                monitoringServices.sendError(e.getMessage(),e);
            }
        }
    }

}
