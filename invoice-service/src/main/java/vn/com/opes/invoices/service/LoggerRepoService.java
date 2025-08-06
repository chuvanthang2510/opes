package vn.com.opes.invoices.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.com.opes.instance.logger.constraints.LogDto;
import vn.com.opes.instance.logger.constraints.LogRepoWorker;
import vn.com.opes.invoices.rest.ApiPaths;


@Slf4j
@Service
public class LoggerRepoService implements LogRepoWorker {

    @Override
    public boolean requestLoggingPaths(String path, String method) {
        return true;
    }



    @Override
    public void save(LogDto logDto) {
        try {
//            apiLogRepo.save(new ApiLog(logDto));
        } catch (Exception throwables) {
            log.error("API LOG ERROR ",throwables);
        }
    }

//    @Override
//    public boolean hasConsumer() {
//        return false;
//    }
}
