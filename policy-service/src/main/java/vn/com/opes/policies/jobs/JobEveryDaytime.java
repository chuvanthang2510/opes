package vn.com.opes.policies.jobs;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.policies.dao.cache.jobs.CacheJobsData;
import vn.com.opes.policies.service.invoice.InvoiceService;
import vn.com.opes.policies.service.system.EventManagerService;

import java.util.Iterator;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class JobEveryDaytime {
    @Autowired
    private CacheJobsData cacheJobsData;

    @Autowired
    private EventManagerService eventManagerService;

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private InvoiceService invoiceService;


    void recallPendingInvoice(){
        try {
            log.info("running job recallPendingInvoice");
            if (cacheJobsData.getPendingInvoicesTaskIds().isEmpty()){
                return;
            }
            log.info("running job recallPendingInvoice --- 1");

            Iterator<String> iterator = cacheJobsData.getPendingInvoicesTaskIds().iterator();
            if (!iterator.hasNext()){
                return;
            }
            String goodCode = iterator.next();
            log.info("running job recallPendingInvoice --- 2 {}",goodCode);
            if (goodCode != null) {
                iterator.remove();
                invoiceService.sendMessageAutoExportInvoice(goodCode);
//                eventManagerService.triggerEventInvoker(id);
            }
        }
        catch (Exception e){
            monitoringServices.sendError("recallPendingInvoice",e);
            log.error("exception here!",e);
        }
    }

    void recallPendingInvokeServices(){
        try {
            if (cacheJobsData.getPendingEventInvokerTaskIds().isEmpty()){
                return;
            }

            Iterator<Long> iterator = cacheJobsData.getPendingEventInvokerTaskIds().iterator();
            if (!iterator.hasNext()){
                return;
            }

            Long id = iterator.next();
            if (id != null) {
                iterator.remove();
                cacheJobsData.getPendingEventInvokerTaskIdsProcessing().add(id, 290, TimeUnit.SECONDS);
                eventManagerService.triggerEventInvoker(id);
            }
        }
        catch (Exception e){
            monitoringServices.sendError("recallPendingInvokeServices",e);
            log.error("exception here!",e);
        }
    }
}
