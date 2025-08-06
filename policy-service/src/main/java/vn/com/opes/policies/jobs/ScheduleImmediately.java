package vn.com.opes.policies.jobs;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import vn.com.opes.integration.coinsurance.job.CoinsuranceJob;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.policies.service.invoice.AutomaticInvoiceService;

import javax.annotation.PostConstruct;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Slf4j
public class ScheduleImmediately {

    @Autowired
    private JobImmediately jobImmediately;

    @Autowired
    private ScanFailureTasks scanFailureTasks;

    @Autowired
    private CoinsuranceJob coinsuranceJob;

    @Autowired
    private AutomaticInvoiceService automaticInvoiceService;

    @PostConstruct
    void init() {

    }

    @Scheduled(cron = "0/2 * * * * *")
    public void doItEveryTwoSeconds(){
        jobImmediately.autoRunByGoodCode();
    }

    @Scheduled(cron = "0/9 * * * * *")
    public void doItEveryNineSeconds(){
        jobImmediately.reCreateFileTask();
    }

    @Scheduled(cron = "0 */10 * * * *")
    @SchedulerLock(name = "${caches.prefixName}:failure-immediately-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void scanForFailureTask(){
        scanFailureTasks.scanFailureForImmediately();
    }

    @Scheduled(cron = "0 0/3 * * * *")
    @SchedulerLock(name = "${caches.prefixName}:immediately-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void scanImmediatelyTask(){
        jobImmediately.scanImmediatelyJob();
    }

    @Scheduled(cron = "${config.cron.job-immediately-cache:0/10 * * * * *}")
    public void processExistTaskFromCache(){
        jobImmediately.executeAutoJobsTask();
    }


    @Scheduled(cron = "0 */1 * * * *")
    @SchedulerLock(name = "${caches.prefixName}:automatic-invoice-immediately-exporter", lockAtLeastFor = "5s", lockAtMostFor = "45s")
    public void exportAutomaticInvoice() {
        var now = LocalDateTime.now();
        automaticInvoiceService.exportBatchInvoiceInPeriod(
                now.plusMinutes(-5).atZone(DateTimeUtil.ZONE_ID_HANOI).toInstant(),
                now.atZone(DateTimeUtil.ZONE_ID_HANOI).toInstant()
        );
    }

    @Scheduled(fixedRate = 300000)
    public void retryCoinsuranceError(){
        coinsuranceJob.retryErrorPolicy();
    }
}
