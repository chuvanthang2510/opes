package vn.com.opes.invoices.jobs;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import vn.com.opes.instance.app.AppStatusInfo;
import vn.com.opes.integration.kafka.service.KafkaProducerClient;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.invoices.cache.CacheConfig;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.dao.domain.InvoiceGovInformTask;
import vn.com.opes.invoices.dao.domain.InvoiceRequestTask;
import vn.com.opes.invoices.dao.repos.InvoiceGovInformTaskRepo;
import vn.com.opes.invoices.dao.repos.InvoiceRequestRepo;
import vn.com.opes.invoices.dao.repos.InvoiceRequestTaskRepo;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.kafka.KafkaInternalInvoiceTask;
import vn.com.opes.invoices.kafka.KafkaInternalInvoiceTopic;
import vn.com.opes.invoices.service.InvoiceSupporterService;
import vn.com.opes.invoices.service.InvoiceTask04EmailSender;
import vn.com.opes.invoices.service.ManagerService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleDbScanning {

    @Value("${job.enabled}")
    private boolean jobEnabled;

    private final InvoiceSupporterService invoiceSupporterService;
    private final CacheInvoices cacheInvoices;
    private final CacheConfig cacheConfig;
    private final ActiveLockService activeLockService;
    private final KafkaProducerClient kafkaProducerClient;
    private final InvoiceRequestTaskRepo invoiceRequestTaskRepo;
    private final InvoiceTask04EmailSender invoiceTask04EmailSender;
    private final InvoiceGovInformTaskRepo invoiceGovInformTaskRepo;
    private final AppStatusInfo appStatusInfo;
    private final ManagerService managerService;

    private static final String process_scanning_db = "process_scanning_db";
    private static final String fail_and_overtime_scanning = "fail_and_overtime_scanning";
    private static final String file_download_scanning = "file_download_scanning";

    private static final int pageSize = 300;



    private PageRequest paging() {
        return PageRequest.of(0, pageSize);
    }


    private void updateTaskSentFailure(InvoiceGovInformTask task, String backStatus){
        task.setStatus(backStatus);
        if (task.getExecutionCounter() == null){
            task.setExecutionCounter(0L);
        }
        task.setLastUpdate(Instant.now());
        task.setExecutionCounter(task.getExecutionCounter()+1);
        invoiceGovInformTaskRepo.save(task);
    }

    private void updateTaskSentFailure(InvoiceRequestTask task, String backStatus){
        task.setStatus(backStatus);
        if (task.getExecutionCounter() == null){
            task.setExecutionCounter(0L);
        }
        task.setLastUpdate(Instant.now());
        task.setExecutionCounter(task.getExecutionCounter()+1);
        invoiceRequestTaskRepo.save(task);
    }

    private void updateTaskSentFailure(Long id, String status, Long counter){
        try {
            invoiceRequestTaskRepo.updateStatus(id,status,counter);
        }
        catch (Exception ex){
            log.error(ex.getMessage(),ex);
        }
    }


    private void recoverOvertime(boolean isUrgentMode){
        try {
            if (activeLockService.setLock(fail_and_overtime_scanning, 200)){
                var isDisabled = invoiceSupporterService.isDisableAllJob();
                if (!isDisabled) {
                    appStatusInfo.countIncomeRequest("jbInvOver",fail_and_overtime_scanning);
                    var xTimeAgo = Instant.now().minus(1, ChronoUnit.HOURS);
                    var listCheckingStatus =List.of(
                            InvoiceRequestStatus.getStatusSubmission().getWorkingStatus(),
                            InvoiceRequestStatus.getStatusSubmission().getFailKafkaStatus(),
                            InvoiceRequestStatus.getStatusExport().getWorkingStatus(),
                            InvoiceRequestStatus.getStatusExport().getFailKafkaStatus(),
                            InvoiceRequestStatus.getStatusGov().getWorkingStatus(),
                            InvoiceRequestStatus.getStatusGov().getFailKafkaStatus(),
                            InvoiceRequestStatus.getStatusAlert().getWorkingStatus(),
                            InvoiceRequestStatus.getStatusAlert().getFailKafkaStatus()
                    );
                    var paging = paging();
                    var stopInNormalCondition = 20;
                    if (isUrgentMode){
                        stopInNormalCondition = paging.getPageSize() + 2;
                    }

                    // INVOICE
                    List<KafkaInternalInvoiceTask> listRequestKafkaFail = new ArrayList<>();
                    List<InvoiceRequestTask> listRequest = invoiceRequestTaskRepo.listRequestOvertimeProcessing(xTimeAgo,listCheckingStatus, paging);
                    if (!listRequest.isEmpty()){
                        listRequest.forEach(InvoiceRequestTask::setIncExecutionCounter);
                        invoiceRequestTaskRepo.saveAllAndFlush(listRequest);

                        int counter  = 0;

                        for (var task : listRequest){
                            var message = new KafkaInternalInvoiceTask(task.getId(), task.getStatus());
                            if(counter < stopInNormalCondition){
                                var exeStatus = InvoiceRequestStatus.getExeWorking(task.getStatus());
                                if (exeStatus != null){
                                    kafkaProducerClient
                                            .sendMessageFuture(exeStatus.getKafkaTopic(), message)
                                            .addCallback(result -> {
                                            }, ex -> {
                                                log.error(ex.getMessage(),ex);
                                                updateTaskSentFailure(task, exeStatus.getFailKafkaStatus());
                                                listRequestKafkaFail.add(message);
                                            });
                                }
                            }
                            else{
                                listRequestKafkaFail.add(message);
                            }

                            counter++;
                        }
                    }



                    // GOV INFORM
                    var statusGovConfig = InvoiceRequestStatus.getStatusGovInforms();
                    var listGov = invoiceGovInformTaskRepo.listRequestOvertimeProcessing(
                            xTimeAgo,
                            List.of(statusGovConfig.getWorkingStatus()
                                    ,statusGovConfig.getFailKafkaStatus()),
                            paging
                    );
                    if (!listGov.isEmpty()){
                        listGov.forEach(InvoiceGovInformTask::setIncExecutionCounter);
                        invoiceGovInformTaskRepo.saveAllAndFlush(listGov);
                        int counter  = 0;

                        for (var task : listGov){
                            var message = new KafkaInternalInvoiceTask(task.getId(), task.getStatus());
                            if(counter < stopInNormalCondition){
                                kafkaProducerClient
                                        .sendMessageFuture(statusGovConfig.getKafkaTopic(), message)
                                        .addCallback(result -> {
                                        }, ex -> {
                                            log.error(ex.getMessage(),ex);
                                            updateTaskSentFailure(task, statusGovConfig.getFailKafkaStatus());
                                            listRequestKafkaFail.add(message);
                                        });
                            }
                            else{
                                listRequestKafkaFail.add(message);
                            }

                            counter++;
                        }
                    }



                    var totalSize = listRequest.size() + listGov.size();
                    boolean isAlamMode = false;
                    // make sure everything are working in a good condition.
                    if (totalSize >= paging.getPageSize()){
                        appStatusInfo.countErrors("overtime:overLimit300");
                        dailyReport(true);
                        cacheConfig.setEnableTurnOnAlamMode(2L);
                        isAlamMode = true;
                    }
                    else{
                        cacheConfig.setDisableTurnOnAlamMode();
                    }

                    if (totalSize > 0 || isUrgentMode){
                        var messageReports = new StringBuffer(
                                "Tổng yêu cầu: "+totalSize
                                + " (INV request: "+listRequest.size() + "GOV Inform: "+listGov.size() +")"
                                + "</br> Tổng tiếp đẩy kafka: "+(totalSize - listRequestKafkaFail.size())
                                + "</br> Chế độ khẩn cấp: "+isUrgentMode
                                + "</br> Chế độ cảnh báo nội bộ: "+isAlamMode
                                + "</br> Chấp nhận tối đa sử lý: "+stopInNormalCondition);

                        listRequestKafkaFail.forEach((v)->messageReports.append("</br> Task: ").append(v.getRequestId()).append(" => ").append(v.getCurrentStatus()));

                        invoiceTask04EmailSender.sendHookErrorInvoiceTeamsChannel(
                                "[invoice] Luồng overtime phat hanh",
                                messageReports.toString());
                    }

                    if (isUrgentMode){
                        if (!isAlamMode){
                            // normally maybe in testing mode.
                            dailyReport(isAlamMode);
                        }
                    }
                }
                activeLockService.setUnLock(fail_and_overtime_scanning, 200);
            }
        }
        catch (Exception ex){
            log.error("error: {}",ex.getMessage(), ex);
        }
    }

    private void dailyReport(boolean isAlamMode){
        var dateStr = DateTimeUtil.format(LocalDate.now(DateTimeUtil.ZONE_ID_HANOI),"yyyy-MM-dd");
        managerService.reportDaily(dateStr, isAlamMode);
    }



    @Scheduled(cron = "0 0 0/1 * * *")
    @SchedulerLock(name = "${caches.prefixName}:overtime-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void scanFailureOvertime() {
        if (!jobEnabled) return;

        var timeNow = LocalDateTime.ofInstant(Instant.now(),DateTimeUtil.ZONE_ID_HANOI);

        log.info("local timeNow: {}",timeNow);
        if (cacheConfig.enableRunJobInUrgentMode()){
            recoverOvertime(true);
        }
        else{
            if (timeNow.getHour() > 4 && timeNow.getHour() < 23){
                recoverOvertime(false);
            }
        }

        if (timeNow.getHour() == 3){
            var dateStr = DateTimeUtil.format(timeNow.toLocalDate().minusDays(1),"yyyy-MM-dd");
            managerService.reportDaily(dateStr, false);
        }
        else if (timeNow.getHour() == 12 || timeNow.getHour() == 18){
            var dateStr = DateTimeUtil.format(timeNow.toLocalDate(),"yyyy-MM-dd");
            managerService.reportDaily(dateStr, false);
        }

    }

    @Scheduled(cron = "30 0/9 * * * *")
    @SchedulerLock(name = "${caches.prefixName}:file-download-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void scanFailureDownloadAndOvertime() {
        if (!jobEnabled) return;

        boolean isUrgentMode = cacheConfig.enableRunJobInUrgentMode();
        if (!isUrgentMode){
            var time = LocalDateTime.now().getHour();
            if (time < 5){
                return;
            }
        }

        // alert mode
        if (cacheConfig.turnOnAlamMode()){
            dailyReport(true);
        }

        try {
            if (activeLockService.setLock(file_download_scanning, 200)){
                log.info("{} job file and health check.. ",Instant.now());
                var isDisabled = invoiceSupporterService.isDisableAllJob();
                if (!isDisabled) {

                    // trigger urgent mode!
                    if (isUrgentMode){
                        recoverOvertime(isUrgentMode);
                    }

                    appStatusInfo.countIncomeRequest("jbInvFile",file_download_scanning);
                    var ignoredIds = new ArrayList<>(cacheInvoices.getRequestIdsDownloadPdfFileExport());

                    var paging = paging();

                    var listRequest = ignoredIds.isEmpty()
                            ? invoiceRequestTaskRepo.listRequestDownloadFileWaiting(paging)
                            : invoiceRequestTaskRepo.listRequestDownloadFileWaitingIgnore(ignoredIds, paging);

                    if (!listRequest.isEmpty()){
                        listRequest.forEach(e ->{
                            e.setIncExecutionCounter();
                            cacheInvoices.getRequestIdsDownloadPdfFileExport().add(e.getId(), 5, TimeUnit.MINUTES);
                        });

                        invoiceRequestTaskRepo.saveAllAndFlush(listRequest);
                        for(var task: listRequest){
                            var message = new KafkaInternalInvoiceTask(task.getId(), task.getStatus());
                            kafkaProducerClient
                                    .sendMessageFuture(InvoiceRequestStatus.topic_invoice_internal_download_pdf_recover, message)
                                    .addCallback(result -> {
//                                    updateTaskSentSuccess(task,RequestStatus.EXPORT_PROCESSING);
                                    }, ex -> {
                                        log.error(ex.getMessage(),ex);
//                                        updateTaskSentFailure(task,RequestStatus.EXPORT_WAITING);
                                    });
                        }
                    }
                }
                activeLockService.setUnLock(file_download_scanning, 200);
            }
//            else {
//                activeLockService.checkLockWhenException(file_download_scanning, 200);
//            }
        }
        catch (Exception ex){
            log.error("error:{}",ex.getMessage(), ex);
//            activeLockService.checkLockWhenException(file_download_scanning, 200);
        }
    }

    @Scheduled(cron = "0/20 * * * * *")
    @SchedulerLock(name = "${caches.prefixName}:invoice-scanning", lockAtLeastFor = "30s", lockAtMostFor = "3m")
    public void jobScanning() {
        if (!jobEnabled) return;

        try {
            if (activeLockService.setLock(process_scanning_db, 200)){
                var isDisabled = invoiceSupporterService.isDisableAllJob();
                if (cacheConfig.enableRunJobInvoice() && !isDisabled) {
                    appStatusInfo.countIncomeRequest("jbInvProc",process_scanning_db);
                    var listKafkaTopics = new ArrayList<KafkaInternalInvoiceTopic>();

                    // export to vnpt
                    var listCheckingStatus = new ArrayList<>(
                            InvoiceRequestStatus.getStatusExport().getCheckingStatus()
                    );

                    // submission checking
                    listCheckingStatus.addAll(InvoiceRequestStatus.getStatusSubmission().getCheckingStatus());

                    // government checking
                    listCheckingStatus.addAll(InvoiceRequestStatus.getStatusGov().getCheckingStatus());

                    // alert email checking
                    if (cacheConfig.enableRunJobInvoiceSendEmail()){
                        listCheckingStatus.addAll(InvoiceRequestStatus.getStatusAlert().getCheckingStatus());
                    }

                    var xTimeAgo = Instant.now().minus(30, ChronoUnit.SECONDS);

                    // INVOICE TASKS
                    var listRequest =
                            invoiceRequestTaskRepo.listRequestNeedProcess(
                                    xTimeAgo,
                                    listCheckingStatus,
                                    paging()
                            );
                    var mapReports = new HashMap<String,Integer>();
                    if (!listRequest.isEmpty()){
                        listRequest.forEach(e -> {
                            e.setLastUpdate(Instant.now());
                            var exeConfig = InvoiceRequestStatus.getExeChecking(e.getStatus());
                            e.setIncExecutionCounter();
                            if (exeConfig != null){
                                var message = new KafkaInternalInvoiceTask(e.getId(), e.getStatus());
                                var failExecutionCounter = e.getExecutionCounter();
                                listKafkaTopics.add(new KafkaInternalInvoiceTopic(
                                        exeConfig.getKafkaTopic(),
                                        exeConfig.getFailKafkaStatus() ,
                                        failExecutionCounter,
                                        message
                                ));
                                e.setStatus(exeConfig.getWorkingStatus());

                                int count = mapReports.computeIfAbsent(e.getStatus(), k -> 0)+1;
                                mapReports.put(e.getStatus(), count);
                            }

                        });
                        invoiceRequestTaskRepo.saveAllAndFlush(listRequest);
                    }


                    var saveListGov = new ArrayList<InvoiceGovInformTask>();
                    var statusGovConfig = InvoiceRequestStatus.getStatusGovInforms();

                    // GOV INFORM TASKS
                    invoiceGovInformTaskRepo.listRequestNeedProcess(
                            xTimeAgo,
                            new ArrayList<>(statusGovConfig.getCheckingStatus()),
                            paging()
                    ).forEach(e -> {
                        e.setIncExecutionCounter();
                        saveListGov.add(e);
                        e.setLastUpdate(Instant.now());
                        var failExecutionCounter = e.getExecutionCounter();

                        var message = new KafkaInternalInvoiceTask(e.getId(), e.getStatus());
                        listKafkaTopics.add(new KafkaInternalInvoiceTopic(
                                statusGovConfig.getKafkaTopic(),
                                statusGovConfig.getFailKafkaStatus() ,
                                failExecutionCounter,
                                message
                        ));
                        e.setStatus(statusGovConfig.getWorkingStatus());
                        int count = mapReports.getOrDefault(e.getStatus(), 0)+1;
                        mapReports.put(e.getStatus(), count);
                    });

                    if (!saveListGov.isEmpty()){
                        invoiceGovInformTaskRepo.saveAllAndFlush(saveListGov);
                    }


                    if (!listKafkaTopics.isEmpty()){
                        for(var topic: listKafkaTopics){
                            kafkaProducerClient
                                    .sendMessageFuture(topic.getTopic(), topic.getMessage())
                                    .addCallback(result -> {
//                                    updateTaskSentSuccess(task,RequestStatus.EXPORT_PROCESSING);
                                    }, ex -> {
                                        log.error(ex.getMessage(),ex);
                                        updateTaskSentFailure(topic.getMessage().getRequestId(), topic.getFailKafkaStatus(), topic.getExecutionCounter());
                                    });
                        }

                        var messageReports = new StringBuffer("Tổng yêu cầu: "+listRequest.size()
                                + "</br> Tổng tiếp đẩy kafka: "+listKafkaTopics.size());

                        mapReports.forEach((k,v)->messageReports.append("</br>").append(k).append(": ").append(v));

                        invoiceTask04EmailSender.sendHookInfoInvoiceTeamsChannel(
                                "[invoice] Luồng Phát hành hoá đơn VAT",
                                messageReports.toString());
                    }
                }
                activeLockService.setUnLock(process_scanning_db, 200);
            }
//            else{
//                activeLockService.checkLockWhenException(process_scanning_db, 200);
//            }

        } catch (Exception ex) {
            log.error("error:{}",ex.getMessage(), ex);
//            activeLockService.checkLockWhenException(process_scanning_db, 200);
        }

    }

}
