package vn.com.opes.invoices.jobs;


import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.com.opes.instance.app.AppStatusInfo;
import vn.com.opes.invoices.dao.domain.ActiveLocking;
import vn.com.opes.invoices.dao.repos.ActiveLockingRepo;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@AllArgsConstructor
public class ActiveLockService {
    private final ActiveLockingRepo activeLockingRepo;
    public boolean setLock(String processName, long inSeconds){
        var list = activeLockingRepo.findByLockProcessName(processName);
        if (!list.isEmpty()){
            AtomicInteger counter = new AtomicInteger();
            list.forEach(activeLocking -> {
                if (activeLocking.getLockEndTime() == null
                    || activeLocking.getLockEndTime().isBefore(Instant.now())){
                    activeLockingRepo.delete(activeLocking);
                    counter.getAndIncrement();
                }
            });

            if (counter.get() != list.size()){
                return false;
            }
        }
        try {
            var status = "LOCKED";
            var startTime = Instant.now();
            var endTime = startTime.plus(inSeconds, ChronoUnit.SECONDS);
            var lock = new ActiveLocking(processName);
            lock.setLockStatus(status);
            lock.setLockStartTime(startTime);
            lock.setLockEndTime(endTime);
            activeLockingRepo.saveAndFlush(lock);
            return true;
        }
        catch (Exception ex){
            log.error(ex.getMessage(),ex);
        }
        return false;
    }

    public boolean setUnLock(String processName, long inSeconds){
        activeLockingRepo.deleteByLockProcessName(processName);
        return true;
    }

}
