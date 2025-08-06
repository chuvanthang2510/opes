package vn.com.opes.policies.jobs;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import vn.com.opes.policies.service.invoice.AutomaticInvoiceService;

import javax.annotation.PostConstruct;
import java.time.LocalDate;

@Slf4j
public class ScheduleEveryNight {

    @Autowired
    private JobEveryNight jobEveryNight;

    @Autowired
    private JobImmediately jobImmediately;

    @Autowired
    private AutomaticInvoiceService automaticInvoiceService;

    @PostConstruct
    void init() {
    }

    @Scheduled(cron = "58 30 21 * * *")
    @SchedulerLock(name = "${caches.prefixName}:daily-cleaner", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void dailyCleaner(){
        jobEveryNight.nightlyCleaner();
    }

    @Scheduled(cron = "58 58 22 * * *")
    @SchedulerLock(name = "${caches.prefixName}:daily-auto-planing", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void dailyAutoPlaning(){
        jobEveryNight.nightlyAutoPlaning();
    }

    @Scheduled(cron = "0 0/20 0-4 * * *")
    @SchedulerLock(name = "${caches.prefixName}:daily-auto-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void dailyAutoScanning(){
        jobEveryNight.nightlyAutoScanning();
    }


    @Scheduled(cron = "0/5 * 0-5 * * *")
    public void dailyAutoApply(){
        jobImmediately.executeAutoJobsTask();
    }


    @Scheduled(cron = "0 0 6 * * *")
    @SchedulerLock(name = "${caches.prefixName}:daily-reports", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void dailyAutoReports(){
        log.info("trigger dailyAutoReports");
        jobEveryNight.nightlyReports();
    }

    @Scheduled(cron = "0 0 20 * * *")
    @SchedulerLock(name = "${caches.prefixName}:automatic-invoice-exporter", lockAtLeastFor = "10m", lockAtMostFor = "30m")
    public void exportAutomaticInvoice(){
        automaticInvoiceService.exportDailyInvoice(LocalDate.now());
    }




//    @Scheduled(cron = "0 0/5 * * * *")
//    @Scheduled(cron = "0 * * * * ?")
//    @SchedulerLock(name = "${caches.prefixName}-job-fdc-db-scaner", lockAtLeastFor = "10s", lockAtMostFor = "3m")
//    public void runEntry() {
//        jobAutoCircle.dailyAutoScanning();
//        jobAutoCircle.dailyAutoApply();
//    }
//
//    @Scheduled(cron = "0/5 * * * * *")
//    public void processPolicies() {

//    }

}
