package vn.com.opes.policies.jobs;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "3m")
@ConditionalOnProperty(value = "opes.jobs.enabled", havingValue = "true")
public class ScheduledJobs {
    @Bean
    public ScheduleEveryNight job() {
        return new ScheduleEveryNight();
    }

    @Bean
    public ScheduleImmediately immediately() {
        return new ScheduleImmediately();
    }

    @Bean
    public ScheduleEveryDaytime everyDaytime(){return new ScheduleEveryDaytime();}
}
