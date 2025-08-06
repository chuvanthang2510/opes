package vn.com.opes.policies.jobs;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.policies.dao.cache.jobs.CacheJobsData;
import vn.com.opes.policies.dao.domain.SysLogReports;
import vn.com.opes.policies.dao.donamic.PkgJobsFunc;
import vn.com.opes.policies.dao.dto.PolTaskDto;
import vn.com.opes.policies.dao.enums.JobStatus;
import vn.com.opes.policies.dao.repos.JobPolTasksRepo;
import vn.com.opes.policies.dao.repos.SysLogReportsRepo;
import vn.com.opes.policies.emb.TracesLogging;
import vn.com.opes.policies.service.payment.PaymentService;
import vn.com.opes.policies.service.policies.PoliciesService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class JobEveryNight {

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private JobPolTasksRepo jobPolTasksRepo;

    @Autowired
    private PkgJobsFunc pkgJobsFunc;

    @Autowired
    private CacheJobsData cacheJobsData;

    @Autowired
    private PoliciesService policiesService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private SysLogReportsRepo sysLogReportsRepo;

    @Autowired
    private TracesLogging tracesLogging;

    private static final int pageSize = 1000;

    private PageRequest paging(){
        return PageRequest.of(0, pageSize);
    }

    Map<Long, PolTaskDto> pendingJobs(List<Long> remaining){
        if (remaining.size() > (pageSize * 0.3)){return Map.of();}
        var list = remaining.isEmpty()
                ? jobPolTasksRepo.findAllByStatus(JobStatus.WAITING, paging())
                : jobPolTasksRepo.findAllByStatusAndIdNotIn(JobStatus.WAITING, remaining, paging());

        return list.stream()
                .filter(e -> !cacheJobsData.getAutoCircleProcessingId().contains(e.getId()))
                .map(PolTaskDto::new)
                .collect(Collectors.toMap(PolTaskDto::getId, e -> e));
    }


    public void nightlyAutoScanning() {
        List<Long> remaining = new ArrayList<>(cacheJobsData.getAutoCircleProcessingId());

        var set = cacheJobsData.getAutoJobsTasks().keySet();
        for (Long id : set) {
            if (id != null) {
                remaining.add(id);
            }
        }
        Map<Long, PolTaskDto> map = pendingJobs(remaining);

//        if (ids.isEmpty()) {
//            map = jobPolTasksRepo.findAllByStatus(JobStatus.WAITING)
//                    .stream()
//                    .filter(e -> !cacheJobsData.getAutoCircleProcessingId().contains(e.getId()))
//                    .map(PolTaskDto::new)
//                    .collect(Collectors.toMap(PolTaskDto::getId, e -> e));
//        } else {
//            map = jobPolTasksRepo.findAllByStatusAndIdNotIn(JobStatus.WAITING, ids)
//                    .stream()
//                    .filter(e -> !cacheJobsData.getAutoCircleProcessingId().contains(e.getId()))
//                    .map(PolTaskDto::new)
//                    .collect(Collectors.toMap(PolTaskDto::getId, e -> e));
//        }
        if (!map.isEmpty()){
            cacheJobsData.getAutoJobsTasks().putAll(map);
        }

    }

    private void processPlaningResult(String running, String result) {
        if (!"OK".equals(result)) {
            monitoringServices.sendError(running, result);
        }
    }

    public void nightlyAutoPlaning() {
        // planing for renew policy
        String result = pkgJobsFunc.autoRenewPlaningNightly();
        log.info(result);
        processPlaningResult("autoRenewPlaningNightly", result);

        // planing for expired
        result = pkgJobsFunc.autoExpiredPlaningNightly();
        log.info(result);
        processPlaningResult("autoExpiredPlaningNightly", result);


        result = pkgJobsFunc.autoPlaningNightly();
        log.info(result);
        processPlaningResult("autoPlaningNightly", result);
    }

    public void nightlyCleaner() {
        String result = pkgJobsFunc.dailyCleanerNightly();
        log.info(result);
        processPlaningResult("dailyCleanerNightly", result);
    }

    private String makeRows(List<String> rows){
        return "<tr>" + rows.stream().map(e ->  "<td>"+e+"</td>").collect(Collectors.joining()) + "</tr>";
    }

    public void sendReportDaily() {
//        final String line = "-----------------------------------------------------------------------------------";
//        final String lineShort = "------------------------------";
//        final String newLine = "<br/>";
        final String sent = "SENT";
        List<SysLogReports> list = sysLogReportsRepo.findAllByStatusNotOrderById(sent);
        var listOfRows = list.stream().map(e -> makeRows(new ArrayList<>(){{
            add(e.getId()+"#"+e.getTaskCode());
            add(DateTimeUtil.formatAsTime(e.getInsertTime()));
            add(DateTimeUtil.formatAsTime(e.getUpdateTime()));
            add((e.getUpdateTime().getEpochSecond() - e.getInsertTime().getEpochSecond())+"(s)");
            add(e.getInsertBy());
            add(e.getTaskContent());
            add(e.getTaskResult());
            add("(time)");
            e.setStatus("SENT");
        }})).collect(Collectors.toList());

        listOfRows.add(0, makeRows(new ArrayList<>(){{
            add("Id");
            add("Insert");
            add("Update");
            add("Duration");
            add("Insert by");
            add("Content");
            add("Result");
            add("#");
        }}));

        sysLogReportsRepo.saveAll(list);

        var stylate = "<style>" +
                "table, th, td {" +
                "  border:1px solid black;" +
                "}" +
                "</style>" +
                "<b>Kính gửi,</b></br></br>";
        var bottomLine = "<u>Lưu ý:</u></br>" +
                "<i>Thông báo này được tạo bởi chương trình quản lý, vui lòng không trả lời lại email này.</i>";
        var content = stylate
                +"Tổng số báo cáo trong ngày: <b>" +list.size()+"</b>"
                +"</br><table>"
                + String.join("",listOfRows) +"</table><br/><br/>"
                +bottomLine;


        monitoringServices.sendReport(
                "Daily report " + DateTimeUtil.toDateString(Instant.now()),
                content, "bao cao"
                );
    }

    public void nightlyReports() {
        String result = pkgJobsFunc.dailyReporterNightly();
        log.info(result);
        log.info("DAILY report result");
        processPlaningResult("dailyReporterNightly", result);
        if ("OK".equals(result)) {
            sendReportDaily();
        }

        tracesLogging.sendRequestFailureReport();
    }
}
