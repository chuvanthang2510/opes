package vn.com.opes.policies.jobs;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import vn.com.opes.policies.dao.cache.jobs.CacheJobsData;
import vn.com.opes.policies.dao.repos.LogEventInvokersRepo;
import vn.com.opes.policies.dao.repos.LogFileTasksRepo;
import vn.com.opes.policies.dao.repos.LogInvoiceTaskRepo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ScanFailureTasks {

    @Autowired
    private CacheJobsData cacheJobsData;


    @Autowired
    private LogFileTasksRepo logFileTasksRepo;

    @Autowired
    private LogEventInvokersRepo logEventInvokersRepo;


    @Autowired
    private LogInvoiceTaskRepo logInvoiceTaskRepo;

    private static final int pageSize = 1000;

    private PageRequest paging(){
        return PageRequest.of(0, pageSize);
    }



    List<String> invoicePendingGoodCode(List<String> remaining){
        if (remaining.size() > (pageSize * 0.3)){return new ArrayList<>();}
        return remaining.isEmpty()
                ? logInvoiceTaskRepo.listGoodCodes(paging())
                : logInvoiceTaskRepo.listGoodCodesRemaining(remaining, paging());
    }


    List<Long> eventPendingTaskId(List<Long> remaining){
        if (remaining.size() > (pageSize * 0.3)){return new ArrayList<>();}
        return remaining.isEmpty()
                ? logEventInvokersRepo.listPendingIds(getPageableSortedId())
                : logEventInvokersRepo.listPendingIds(remaining,getPageableSortedId());
    }





    public void scanFailureForDaytime(){

//        TODO why we need to open 2 connection to db here ? think about this...

        List<String> goodCodeRemaining = new ArrayList<>(cacheJobsData.getPendingInvoicesTaskIds());
        List<String> invoiceGoodCode = invoicePendingGoodCode(goodCodeRemaining);
        if (!invoiceGoodCode.isEmpty()){
            Set<String> processing = cacheJobsData.getPendingInvoicesTaskIdsProcessing().readAll();
            cacheJobsData.getPendingInvoicesTaskIds().addAll(
                    invoiceGoodCode.stream().filter(e -> !processing.contains(e)).toList()
            );
        }


        List<Long> remaining = new ArrayList<>(cacheJobsData.getPendingEventInvokerTaskIds());
        List<Long> ids = eventPendingTaskId(remaining);
        if (!ids.isEmpty()){
            Set<Long> process = cacheJobsData.getPendingEventInvokerTaskIdsProcessing();
            cacheJobsData.getPendingEventInvokerTaskIds().addAll(
                    ids.stream().filter(e->!process.contains(e)).toList()
            );
        }
    }





    public void scanFailureForImmediately(){
        scanFileFailureTask();
    }

    private Pageable getPageableSortedId(){
        return PageRequest.of(0, pageSize, Sort.by("id").ascending());
    }



    List<Long> pendingFileFailureTaskId(List<Long> remaining){
        if (remaining.size() > (pageSize * 0.3)){return new ArrayList<>();}
        return remaining.isEmpty()
                ? logFileTasksRepo.listIds(getPageableSortedId())
                : logFileTasksRepo.listIds(remaining,getPageableSortedId());
    }

    private void scanFileFailureTask(){
        // task 1 all gen file failure
        List<Long> remaining = new ArrayList<>(cacheJobsData.getPendingFilesTaskIds());
        Set<Long> process = cacheJobsData.getPendingFilesTaskIdsProcessing();
        if (!process.isEmpty()){
            remaining.addAll(process);
        }
        List<Long> ids = pendingFileFailureTaskId(remaining);
        if (!ids.isEmpty()){
            cacheJobsData.getPendingFilesTaskIds().addAll(
                    ids.stream().filter(e->!process.contains(e)).collect(Collectors.toList())
            );
        }

        // task 2 all invoker failure

    }
}