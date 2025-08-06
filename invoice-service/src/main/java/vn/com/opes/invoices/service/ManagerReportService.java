package vn.com.opes.invoices.service;

import com.opencsv.CSVWriterBuilder;
import lombok.AllArgsConstructor;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.alerts.AlertClientServices;
import vn.com.opes.integration.storage.StorageClientService;
import vn.com.opes.integration.storage.StorageProperties;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.integration.utils.StringUtil;
import vn.com.opes.invoices.dao.domain.ViewSummaryTransaction;
import vn.com.opes.invoices.dao.repos.ViewSummaryTransactionRepo;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ManagerReportService {
    @Autowired private StorageClientService storageClientService;
    @Autowired private StorageProperties storageProperties;
    @Autowired private ViewSummaryTransactionRepo viewSummaryTransactionRepo;
    @Autowired private MonitoringServices monitoringServices;

    public OpesResponseDto<?> exportReport(String date) throws IOException {
        OpesResponseDto<Object> response = new OpesResponseDto<>();
        String fileName = fullFileName(date+"sort_reports.csv");
        var listResult = viewSummaryTransactionRepo.findAllByExportDate(DateTimeUtil.fromLocalString(date,"yyyy-MM-dd"));
        var data = listResult.stream().map(ViewSummaryTransaction::toMapSort).collect(Collectors.toList());
        try {
            writeCsvFile(fileName,data);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        String urlUpload = storageProperties.getUploadEndpoint() + "/drt/u/s/" + Strings.join(List.of("temps","inv"), ',') + "/";
        URI uri = UriComponentsBuilder.fromHttpUrl(urlUpload).path(StringUtil.getName(fileName)).build().toUri();
        var result  = storageClientService.uploadSingleFile(uri.toString(), fileName);
        monitoringServices.sendReport("Bao cao cao hoa don","abc",result);
        return OpesResponseDto.of(result);
    }



    private boolean isCreateFolder = false;
    private String fullFileName(String input) throws IOException {
        var folder = ".schemas";
        if (!isCreateFolder){
            var directory = new File(folder);
            if (!directory.exists()){
                isCreateFolder = directory.mkdir();
            }
        }

        return folder+"/"+input;
    }

    private boolean writeCsvFile(String name, List<LinkedHashMap<String, Object>> data) throws IOException {
        if (data != null && !data.isEmpty()){
            var csvWrite = new CSVWriterBuilder(new FileWriter(name))
                    .withSeparator('|')
                    .build();
            String[] entries = data.get(0).keySet().toArray(new String[0]);
            var listHeader = Arrays.stream(entries).collect(Collectors.toList());
            csvWrite.writeNext(entries);
            data.forEach(e -> {
                csvWrite.writeNext(listHeader.stream().map(h -> e.get(h) + "").toArray(String[]::new));
            });
            csvWrite.flush();
            csvWrite.close();
            return true;
        }
        return false;
    }
}
