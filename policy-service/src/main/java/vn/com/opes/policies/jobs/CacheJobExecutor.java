////package vn.com.opes.policies.jobs;
////
////import lombok.extern.slf4j.Slf4j;
////import org.springframework.beans.factory.annotation.Autowired;
////import org.springframework.stereotype.Component;
////import org.springframework.util.StringUtils;
////import vn.com.opes.instance.monitoring.MonitoringServices;
////import vn.com.opes.policies.dao.cache.jobs.CacheJobsData;
////import vn.com.opes.policies.dao.dto.PolTaskDto;
////import vn.com.opes.policies.dao.enums.BusinessFunc;
////import vn.com.opes.policies.dao.enums.JobStatus;
////import vn.com.opes.policies.dao.repos.JobPolTasksRepo;
////import vn.com.opes.policies.rest.payload.PolDtoResponse;
////import vn.com.opes.policies.rest.payload.ResponseCode;
////import vn.com.opes.policies.service.payment.PaymentService;
////import vn.com.opes.policies.service.policies.PoliciesService;
////
////import java.util.Arrays;
////import java.util.HashMap;
////import java.util.Iterator;
////import java.util.concurrent.TimeUnit;
////
////@Slf4j
////@Component
////public class CacheJobExecutor {
////
////    @Autowired
////    private CacheJobsData cacheJobsData;
////
////    @Autowired
////    private PaymentService paymentService;
////
////    @Autowired
////    private MonitoringServices monitoringServices;
////
////    @Autowired
////    private PoliciesService policiesService;
////
////    @Autowired
////    private JobPolTasksRepo jobPolTasksRepo;
////
//    public void execute(){
//        Iterator<Long> iterator = cacheJobsData.getAutoCircleMapTasks().keySet().iterator();
//        if (!iterator.hasNext()){
//            return;
//        }
//
//        Long id = iterator.next();
//        if (id == null){
//            return;
//        }
//
//        PolTaskDto task = cacheJobsData.getAutoCircleMapTasks().remove(id);
//        if (task == null){
//            return;
//        }
//
//        cacheJobsData.getAutoCircleProcessingId().add(id,3, TimeUnit.MINUTES);
//        PolDtoResponse<Object> response = null;
//        try {
//            var channel = StringUtils.hasText(task.getPolChannel())
//                    ? task.getPolChannel()
//                    : BusinessFunc.channelByPolSumId(task.getPolSumId());
//
//            if (task.getPaymentId() != null && task.getPaymentId() > 0L){
//                response = paymentService.autoService(channel,
//                        task.getProgCode(),
//                        task.getFuncName(),
//                        task.getPaymentId(),
//                        task.getPolSumId(),
//                        task.getChangeId());
//            }
//            else if (task.getChangeId() != null && task.getChangeId() > 0L){
//                monitoringServices.sendAlert(getClass().getSimpleName(),"no implementation on changeId", task);
//                response = new PolDtoResponse<>();
//                response.setResponseConde(ResponseCode.ERROR_NOT_IMPLEMENT_FUNC);
//            }
//            else{
//                response = policiesService.autoPolicy(
//                        task.getFuncName(),
//                        task.getPolSumId(),
//                        new HashMap<>());
//            }
//
//
//            if (response.isSuccess()){
//                jobPolTasksRepo.updateStatus(id, JobStatus.COMPLETED, cacheJobsData.getAppInstanceName());
//            }
//            else{
//                jobPolTasksRepo.updateStatus(id,JobStatus.ERROR, cacheJobsData.getAppInstanceName(), response.getMessage());
//            }
//        } catch (Exception ex) {
//            monitoringServices.sendError(getClass().getSimpleName(), Arrays.asList(task, response),ex);
//            log.error("err",ex);
//        }
//        finally {
//            cacheJobsData.getAutoCircleProcessingId().remove(id);
//        }
//
//    }
////}
