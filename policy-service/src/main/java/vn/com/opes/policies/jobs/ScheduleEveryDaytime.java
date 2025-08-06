package vn.com.opes.policies.jobs;


import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;

import javax.annotation.PostConstruct;

@Slf4j
public class ScheduleEveryDaytime {

    @Autowired
    private ScanFailureTasks scanFailureTasks;

    @Autowired
    private JobEveryDaytime jobEveryDaytime;


    @PostConstruct
    void init() {

    }

    @Scheduled(cron = "* */1 6-22 * * *")
    public void doItEveryTowSeconds(){
        jobEveryDaytime.recallPendingInvokeServices();
    }

    @Scheduled(cron = "*/20 * 6-22 * * *")
//    @SchedulerLock(name = "${caches.prefixName}:daytime-recall-pending-invoice", lockAtLeastFor = "5s", lockAtMostFor = "15s")
    public void doItEveryThreeMinutes(){
        jobEveryDaytime.recallPendingInvoice();
    }


    @Scheduled(cron = "${jobs.cron.daytime-scanning}")
    @SchedulerLock(name = "${caches.prefixName}:daytime-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void scanForFailureTask(){
        scanFailureTasks.scanFailureForDaytime();
    }
}
