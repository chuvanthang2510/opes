package vn.com.opes.invoices.jobs;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.invoices.cache.CacheRequestCallBack;
import vn.com.opes.invoices.dao.repos.InvoiceCoreDetailRepo;
import vn.com.opes.invoices.dao.repos.InvoiceRequestRepo;
import vn.com.opes.invoices.dto.InditCalbackInvoiceUrlDto;
import vn.com.opes.invoices.service.InvoiceOdinService;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@EnableScheduling
@Configuration
public class ScheduleExportInvoice {

    @Autowired
    private CacheRequestCallBack cacheRequestCallBack;

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private InvoiceOdinService invoiceOdinService;

    @Autowired
    private InvoiceCoreDetailRepo invoiceCoreDetailRepo;

    @Autowired
    private InvoiceRequestRepo invoiceRequestRepo;
    private static final int pageSize = 1000;



    private PageRequest paging(){
        return PageRequest.of(0, pageSize);
    }

    private List<Long> pendingExportId(List<Long> remaining){
        if (remaining.size() > (pageSize * 0.3)){return new ArrayList<>();}
        return remaining.isEmpty()
                ? invoiceCoreDetailRepo.listRequestWaiting(paging())
                : invoiceCoreDetailRepo.listRequestWaitingIgnore(remaining,paging());
    }

    @Scheduled(cron = "0 0/5 * * * *")
    @SchedulerLock(name = "${caches.prefixName}:request-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void jobScanning() {
        var listRemaining = new ArrayList<>(cacheRequestCallBack.getIdsRequestCallBack());
        var listProcessing = new ArrayList<>(cacheRequestCallBack.getIdsRequestCallBackInProcessing());
        if (!listProcessing.isEmpty()) {
            listRemaining.addAll(listProcessing);
        }
        var listRequest = pendingExportId(listRemaining)
                .stream().filter(e -> !cacheRequestCallBack.getIdsRequestCallBackInProcessing()
                        .contains(e))
                .collect(Collectors.toList());
        cacheRequestCallBack.getIdsRequestCallBack().addAll(listRequest);

    }

    @Scheduled(cron = "0/30 * * * * *")
    @SchedulerLock(name = "${caches.prefixName}:request-processing-export", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void processingExport(){

        if (cacheRequestCallBack.getIdsRequestCallBack().isEmpty()) {

            return;
        }
        Iterator<Long> iterator = cacheRequestCallBack.getIdsRequestCallBack().iterator();
        if (!iterator.hasNext()) {
            return;
        }
        Long dbWaitingId = iterator.next();
        if (dbWaitingId == null) {
            return;
        }
        iterator.remove();
        if (cacheRequestCallBack.getIdsRequestCallBackInProcessing().contains(dbWaitingId)) {
            return;
        }
        cacheRequestCallBack.getIdsRequestCallBackInProcessing().add(dbWaitingId, 3, TimeUnit.MINUTES);
        try {
            var invOptional = invoiceCoreDetailRepo.findById(dbWaitingId);
            if(invOptional.isEmpty()) {
                log.error("NOT FOUND REQUEST: " + dbWaitingId);
                return;
            }
            var invoice = invOptional.get();
            var requestOptional = invoiceRequestRepo.findById(invoice.getRequestId());
            if(requestOptional.isEmpty()){
                invoice.setMessage("request export invoice not found");
                invoice.setStatusCallBack("SENT_ERROR");
                monitoringServices.sendAlert("ERR invoice.processingCallBackUrl dbWaitingId:" + dbWaitingId, "NOT FOUND");
            }else{
                var request = requestOptional.get();
                InditCalbackInvoiceUrlDto inditCalbackInvoiceUrlDto = new InditCalbackInvoiceUrlDto(request.getInvoiceGoodCode(),
                        request.getInvoiceFileUrl());
                var res = invoiceOdinService.calbackInvoiceUrl(inditCalbackInvoiceUrlDto);
                if(res.isSuccess()){
                    invoice.setStatusCallBack("SENT_DONE");
                }else{
                    if(901 == res.getStatusCode()){
                        invoice.setStatusCallBack("SENT_ERROR");
                    }
                    invoice.setMessage(res.getMessage());
                    monitoringServices.sendAlert("ERR invoice.processingCallBAckUrl dbWaitingId:" + dbWaitingId, "ERROR");
                }
            }
            invoiceCoreDetailRepo.saveAndFlush(invoice);
        }
        catch (Exception ex){
            monitoringServices.sendError("ERR invoice.processingCallBackUrl dbWaitingId:" + dbWaitingId, ex);
            log.error("exception", ex);
        }

    }
}
