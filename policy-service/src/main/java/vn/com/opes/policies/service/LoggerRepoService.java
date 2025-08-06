package vn.com.opes.policies.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.com.opes.instance.logger.constraints.LogDto;
import vn.com.opes.instance.logger.constraints.LogRepoWorker;
import vn.com.opes.policies.rest.ApiPaths;

import java.util.List;
import java.util.Set;


@Slf4j
@Service
public class LoggerRepoService implements LogRepoWorker {


    @Override
    public void save(LogDto logDto) {
        try {
            if (logDto.getRequestPath().startsWith(ApiPaths.policiesApi) ||
                    logDto.getRequestPath().startsWith(ApiPaths.polAliasApi)){
                // log.info("log:data: {}",logDto.toString());
            }
        } catch (Exception throwables) {
            log.error("API LOG ERROR ",throwables);
        }
    }

//    @Override
//    public boolean hasConsumer() {
//        return false;
//    }

    @Override
    public boolean requestLoggingPaths(String path, String method) {
        return path.startsWith(ApiPaths.polAliasApi)
                || path.startsWith(ApiPaths.policiesApi)
                || path.startsWith(ApiPaths.polAdapterApi)
                || path.startsWith(ApiPaths.mgrPaymentApi)
                || path.startsWith(ApiPaths.legaciesApi);
    }

    @Override
    public Set<String> remoteLogUriPattern() {
        return Set.of(
                "/api/ali/policy.*",
                "/api/policies.*",
                "/api/adapter/policy.*",
                "/mgr/payment.*",
                "/api/legacies.*"
        );
    }

    @Override
    public boolean isLogOnRemote(String path) {
        return false;
    }
}
