package vn.com.opes.invoices.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.invoices.dao.domain.InvoiceRequestError;
import vn.com.opes.invoices.dao.domain.InvoiceRequestLog;
import vn.com.opes.invoices.dao.repos.InvoiceRequestErrorRepo;
import vn.com.opes.invoices.dao.repos.InvoiceRequestLogRepo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

@Service
public class LogCheckerService {
    @Autowired
    InvoiceRequestLogRepo invoiceRequestLogRepo;

    @Autowired
    InvoiceRequestErrorRepo invoiceRequestErrorRepo;


    public InvoiceRequestLog getRequestLogById(Long requestId) {
        return invoiceRequestLogRepo.findOneByRequestId(requestId);
    }


    public ByteArrayResource getServiceLogFile(String fileName) throws IOException {
        String archivedFolderPath = "logs/";
        var logFileName = StringUtils.hasText(fileName) ? fileName : "app-instance-local.log";
        String filePath = archivedFolderPath + logFileName;

        ByteArrayResource resource;

        Path path = Paths.get(filePath);
        resource = new ByteArrayResource(Files.readAllBytes(path));
        return resource;
    }

    public Optional<InvoiceRequestError> getInvoiceRequestErrorLog(String polNo, String goodCode) {
        return invoiceRequestErrorRepo.findByGoodCodeOrPolNo(StringUtils.hasText(polNo) ? polNo : goodCode);
    }
}
