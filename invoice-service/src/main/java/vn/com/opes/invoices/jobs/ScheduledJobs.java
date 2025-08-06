package vn.com.opes.invoices.jobs;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "3m")
public class ScheduledJobs {

//    @Bean
//    public ScheduleImmediately immediately() {
//        return new ScheduleImmediately();
//    }

//    @Bean
//    public ScheduleDbScanning dbScanning() {
//        return new ScheduleDbScanning();
//    }

}
