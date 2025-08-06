package vn.com.opes.policies.jobs;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.amqp.AmqpPublisher;
import vn.com.opes.policies.dao.cache.jobs.CacheJobsData;
import vn.com.opes.policies.dao.cache.program.ProgConfigCache;
import vn.com.opes.policies.dao.domain.Payments;
import vn.com.opes.policies.dao.dto.PolTaskDto;
import vn.com.opes.policies.dao.dto.intercom.PoliciesActivatedEventDto;
import vn.com.opes.policies.dao.dto.pays.PaymentObjectDto;
import vn.com.opes.policies.dao.enums.*;
import vn.com.opes.policies.dao.repos.JobPolTasksRepo;
import vn.com.opes.policies.dao.repos.LogFileTasksRepo;
import vn.com.opes.policies.dao.repos.PaymentsRepo;
import vn.com.opes.policies.dao.repos.ViewPolASumPaymentRepo;
import vn.com.opes.policies.kame.cmd.pays.PaymentCommand;
import vn.com.opes.policies.kame.cmd.pols.PolicyFileCommand;
import vn.com.opes.policies.rest.payload.PolDtoResponse;
import vn.com.opes.policies.rest.payload.ResponseCode;
import vn.com.opes.policies.service.intercom.inner.PolicyEventPublisher;
import vn.com.opes.policies.service.invoice.InvoiceService;
import vn.com.opes.policies.service.payment.PaymentService;
import vn.com.opes.policies.service.policies.PolChangeService;
import vn.com.opes.policies.service.policies.PolSingleSepService;
import vn.com.opes.policies.service.policies.PoliciesService;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
public class JobImmediately{
    @Autowired
    private CacheJobsData cacheJobsData;

    @Autowired
    private PoliciesService policiesService;

    @Autowired
    private PolChangeService polChangeService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentCommand paymentCommand;

    //    @Autowired
//    private PaymentsDetailRepo paymentsDetailRepo;
    @Autowired
    private ViewPolASumPaymentRepo viewPolASumPaymentRepo;

    @Autowired
    private PaymentsRepo paymentsRepo;

    @Autowired
    private ProgConfigCache progConfigCache;

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private LogFileTasksRepo logFileTasksRepo;

    @Autowired
    private PolicyFileCommand policyFileCommand;

    @Autowired
    private AmqpPublisher amqpPublisher;

    @Autowired
    private JobPolTasksRepo jobPolTasksRepo;

    @Autowired
    private PolicyEventPublisher policyEventPublisher;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private PolSingleSepService polSingleSepService;


    private static final int pageSize = 1000;

    private PageRequest paging(){
        return PageRequest.of(0, pageSize);
    }

    Map<Long, PolTaskDto> pendingJobs(List<Long> remaining){
        if (remaining.size() > (pageSize * 0.3)){return Map.of();}
        var list = remaining.isEmpty()
                ? jobPolTasksRepo.findAllByStatusAndRunType(JobStatus.WAITING, JobRunType.IMMEDIATELY, paging())
                : jobPolTasksRepo.findAllByStatusAndRunTypeAndIdNotIn(JobStatus.WAITING, JobRunType.IMMEDIATELY, remaining, paging());

        return list.stream()
                .filter(e -> !cacheJobsData.getAutoCircleProcessingId().contains(e.getId()))
                .map(PolTaskDto::new)
                .collect(Collectors.toMap(PolTaskDto::getId, e -> e));
    }


    public void reCreateFileTask() {
        if (cacheJobsData.getPendingFilesTaskIds().isEmpty()) {
            return;
        }

        Iterator<Long> iterator = cacheJobsData.getPendingFilesTaskIds().iterator();
        if (!iterator.hasNext()) {
            return;
        }

        try {
            Long id = iterator.next();
            if (id != null) {
                iterator.remove();
                cacheJobsData.getPendingFilesTaskIdsProcessing().add(id, 90, TimeUnit.SECONDS);
                logFileTasksRepo.findById(id)
                        .ifPresent(logFileTasks -> policyFileCommand.reMakePolicyFilesByTemplate(logFileTasks, id));
            }
        } catch (Exception ex) {
            log.error("exception here!", ex);
        }
    }

    public void autoRunByGoodCode() {
        if (cacheJobsData.getImmediatelyActiveByGoodCode().isEmpty()) {
            return;
        }

        Iterator<String> iterator = cacheJobsData.getImmediatelyActiveByGoodCode().keySet().iterator();
        if (!iterator.hasNext()) {
            return;
        }

        String goodCode = iterator.next();
        if (goodCode == null) {
            return;
        }
        PaymentObjectDto paymentObject = cacheJobsData.getImmediatelyActiveByGoodCode().remove(goodCode);
        if (paymentObject == null) {
            return;
        }


        boolean okToActive = paymentObject.getSaveSuccess();
        boolean shouldKeepRetry = !okToActive;

        log.info("autoRunByGoodCode(): autoRunByGoodCode {} with content {}, okToActive {} and shouldKeepRetry {}",
                goodCode, paymentObject, okToActive, shouldKeepRetry);

        if (shouldKeepRetry) {
            if (!paymentCommand.savePaymentSuccess("auto-active", goodCode, paymentObject.getTransactionId(), paymentObject.getReceiptAmount(), paymentObject.getReceiptDate(), paymentObject.getPaymentTriggerBy())) {

                log.info("autoRunByGoodCode(): implementing the method savePaymentSuccess() for goodCode {} has failed", goodCode);

                if (cacheJobsData.getFailureActiveByGoodCode().containsKey(goodCode)) {
                    Integer counter = cacheJobsData.getFailureActiveByGoodCode().get(goodCode);
                    if (counter != null) {
                        counter += 1;

                        if (counter > 4) {
                            shouldKeepRetry = false;
                            Optional<Payments> check = paymentsRepo.findByGoodCode(goodCode);
                            if (check.isPresent() && PaymentStatus.isSuccess(check.get().getStatus())) {
                                okToActive = true;
                            } else {
                                monitoringServices.sendAlert("can not active pol by payment", "Over try 4 times goodCode: " + goodCode, paymentObject);
                            }
                        } else {
                            cacheJobsData.getFailureActiveByGoodCode().put(goodCode, counter, 5, TimeUnit.MINUTES);
                        }
                    }
                } else {
                    cacheJobsData.getFailureActiveByGoodCode().put(goodCode, 1, 5, TimeUnit.MINUTES);
                }

                if (shouldKeepRetry) {
                    log.info("autoRunByGoodCode(): Put the goodCode {} into the 'ImmediatelyActiveByGoodCode' cache again", goodCode);
                    cacheJobsData.getImmediatelyActiveByGoodCode().put(goodCode, paymentObject);
                }
            }
        }
        log.info("autoRunByGoodCode(): okToActive {} for goodCode {}", okToActive, paymentObject.getGoodCode());

        if (okToActive) {
            try {
                Optional<Payments> check = paymentsRepo.findByGoodCode(goodCode);
                if (check.isPresent()) {
                    Payments payments = check.get();
                    if (PaymentType.isPolPremium(payments.getPaymentType())
                        || PaymentType.isPolPremiumRenewal(payments.getPaymentType())){
                        if (BusinessFunc.isNoOperator(payments.getStatusSuccessFunc())){
                            log.info("is nop function...");
                        }
                        else{
                            List<Long> polSumIds = viewPolASumPaymentRepo.polSumIdsNotActiveByGoodCode(goodCode);

                            log.info("autoRunByGoodCode(): generate a invoice event for the goodCode {} containing the inactivate polSumIds {}",
                                    goodCode, polSumIds.stream().map(String::valueOf).collect(Collectors.joining(",")));

                            if (!polSumIds.isEmpty()) {
                                log.info("job active goodCode: {} with polSumIds: {}",goodCode, polSumIds.stream().map(Object::toString).collect(Collectors.joining(",")));
                                PolDtoResponse<Object> response = policiesService.activePolicy(payments.getStatusSuccessFunc(), true, polSumIds);

                                if (response.isSuccess()) {
                                    var data = new PoliciesActivatedEventDto();
                                    data.setGoodCode(goodCode);
                                    data.setPolSumIds(polSumIds);
                                    policyEventPublisher.sendActivatedPolEvent(data);
                                    invoiceService.sendMessageAutoExportInvoice(goodCode);
                                }


                                if (!response.isSuccess() && !BusinessFunc.isVerifyActive(payments.getStatusSuccessFunc())) {
                                    monitoringServices.sendAlert("autoRunByGoodCode policy error [" + goodCode + "]", response.getMessage(), response);
                                }
                            } else {
                                polSumIds = viewPolASumPaymentRepo.polSumIdsActiveByGoodCode(goodCode);
                                log.info("autoRunByGoodCode(): generate a invoice event for the goodCode {} containing the active polSumIds {}",
                                        goodCode, polSumIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
                                if (!polSumIds.isEmpty()) {
                                    var data = new PoliciesActivatedEventDto();
                                    data.setGoodCode(goodCode);
                                    data.setPolSumIds(polSumIds);
                                    invoiceService.sendMessageAutoExportInvoice(goodCode);
                                }
                            }

                            if (BusinessFunc.isUpdate(payments.getStatusSuccessFunc())){
                                polSumIds = viewPolASumPaymentRepo.polSumIdsActiveByGoodCode(goodCode);
                                if (!polSumIds.isEmpty()){
                                    polSumIds.forEach(polId -> policiesService.autoPolicy(payments.getStatusSuccessFunc(), polId, new HashMap<>()));
                                }
                            }
                            else if (BusinessFunc.isPolicyAlert(payments.getStatusSuccessFunc())){
                                polSumIds = viewPolASumPaymentRepo.polSumIdsActiveByGoodCode(goodCode);
                                if (!polSumIds.isEmpty()) {
                                    log.info("job policy alert with goodCode: {} and polSumIds: {}",goodCode, polSumIds.stream().map(Object::toString).collect(Collectors.joining(",")));
                                    policiesService.issuedPolicyAlert(payments.getStatusSuccessFunc(), true, polSumIds);
                                }
                            }
                        }
                    } else if (PaymentType.isEndorsePremium(payments.getPaymentType())) {

                        //TODO think about this, should be auto approve when payment success?
                        if (BusinessFunc.isUpdate(payments.getStatusSuccessFunc())){
                            List<Long> polSumIds = viewPolASumPaymentRepo.polSumIdsActiveByGoodCode(goodCode);
                            if (!polSumIds.isEmpty()){
                                polSumIds.forEach(polId -> policiesService.autoPolicy(payments.getStatusSuccessFunc(), polId, new HashMap<>()));
                            }
                        }
//                        polChangeService.setApproveChangeStatusByGoodCode(goodCode);

                    }


                } else {
                    monitoringServices.sendAlert("autoRunByGoodCode policy did not find payment  [" + goodCode + "]", "payment Not found", paymentObject);
                }

            } catch (Exception ex) {
                monitoringServices.sendError("EXCEPTION WHEN auto active policy error[" + goodCode + "]", ex);
                log.error("auto active by goodCode error");
            }
        }


    }

    public void scanImmediatelyJob() {
        List<Long> remaining = new ArrayList<>(cacheJobsData.getAutoCircleProcessingId().readAll());
        var listWorking = cacheJobsData.getAutoJobsTasks().readAllMap().keySet();
        for (Long id : listWorking) {
            if (id != null) {
                remaining.add(id);
            }
        }
        Map<Long, PolTaskDto> map = pendingJobs(remaining);
        if (!map.isEmpty()){
            cacheJobsData.getAutoJobsTasks().putAll(map);
        }
    }


    public void  executeAutoJobsTask(){
        Iterator<Long> iterator = cacheJobsData.getAutoJobsTasks().keySet().iterator();
        if (!iterator.hasNext()){
            return;
        }

        Long id = iterator.next();
        if (id == null){
            return;
        }

        PolTaskDto task = cacheJobsData.getAutoJobsTasks().remove(id);
        if (task == null){
            return;
        }

        cacheJobsData.getAutoCircleProcessingId().add(id,3, TimeUnit.MINUTES);
        PolDtoResponse<Object> response = null;
        try {
            var channel = StringUtils.hasText(task.getPolChannel())
                    ? task.getPolChannel()
                    : BusinessFunc.channelByPolSumId(task.getPolSumId());

            if (BusinessFunc.SINGLE_SEPARATION_UPDATE.equals(task.getFuncName())){
                response = polSingleSepService.recreateExtendPol("job-automation", task.getPolSumId(), task.getFuncName());
            }
            else if (BusinessFunc.isReCreateFile(task.getFuncName())){
                response = policiesService.makePolicyFilesByPolSumId(task.getFuncName(), null, task.getPolSumId(), task.getChangeId());
            }
            else if (task.getPaymentId() != null && task.getPaymentId() > 0L){
                response = paymentService.autoService(channel,
                        task.getProgCode(),
                        task.getFuncName(),
                        task.getPaymentId(),
                        task.getPolSumId(),
                        task.getChangeId());
            }
            else if (task.getChangeId() != null && task.getChangeId() > 0L){
                monitoringServices.sendAlert(getClass().getSimpleName(),"no implementation on changeId", task);
                response = new PolDtoResponse<>();
                response.setResponseConde(ResponseCode.ERROR_NOT_IMPLEMENT_FUNC);
            }
            else{
                response = policiesService.autoPolicy(
                        task.getFuncName(),
                        task.getPolSumId(),
                        new HashMap<>());
            }


            if (response.isSuccess()){
                jobPolTasksRepo.updateStatus(id, JobStatus.COMPLETED, cacheJobsData.getAppInstanceName());
            }
            else{
                jobPolTasksRepo.updateStatus(id,JobStatus.ERROR, cacheJobsData.getAppInstanceName(), response.getMessage());
            }
        } catch (Exception ex) {
            monitoringServices.sendError(getClass().getSimpleName(), Arrays.asList(task, response),ex);
            log.error("err",ex);
        }
        finally {
            cacheJobsData.getAutoCircleProcessingId().remove(id);
        }

    }
}
