package vn.com.opes.invoices.service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.dao.repos.InvoiceRequestRepo;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.flow.steps.InvoiceTaskFileDownloader;
import vn.com.opes.invoices.flow.steps.InvoiceTaskUpdater;
import vn.com.opes.invoices.kafka.KafkaInternalInvoiceTask;
import vn.com.opes.invoices.service.vendors.impl.VendorInvoiceService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class InvoiceTask03UpdateService implements InvoiceTaskUpdater, InvoiceTaskFileDownloader {
    @Autowired
    private VendorInvoiceService vendorInvoiceService;

    @Autowired
    private InvoiceRequestRepo invoiceRequestRepo;

    @Autowired
    private CacheInvoices cacheInvoices;

    public OpesResponseDto<Boolean> checkCQTStatus(KafkaInternalInvoiceTask task){
        var result = checkCQTStatus(task.getRequestId(), false);

        if (result.getContent() != null && result.getContent()) {
            checkDownloadInvoicePdfFile(task);
//            // in-case success download now!
//            if (!cacheInvoices.getRequestIdsDownloadPdfFileExport().contains(requestId)) {
//                cacheInvoices.getRequestIdsDownloadPdfFileExport().add(requestId);
//            }
        }
        return result;
    }

    @Override
    public OpesResponseDto<Boolean> checkCQTStatus(Long requestId, boolean force) {
        OpesResponseDto<Boolean> response = new OpesResponseDto<>();
        if (cacheInvoices.getRequestIdsWaitingExportInProcessing().contains(requestId)){
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.appendMessage("there is a processing with requestId: "+requestId);
            return response;
        }

        // make sure the request should be handled only on this.
        cacheInvoices.getRequestIdsWaitingExportInProcessing().add(requestId, 3, TimeUnit.MINUTES);
        var requestCheck = invoiceRequestRepo.findById(requestId);
        if (requestCheck.isPresent()) {
            var request = requestCheck.get();
            if (force || InvoiceRequestStatus.EXPORT_DONE.equals(request.getStatus())
                    || InvoiceRequestStatus.EXPORT_GOV_PROCESSING.equals(request.getStatus())) {
                var result = vendorInvoiceService.updateCQTStatus(request);
                cacheInvoices.getRequestIdsWaitingExportInProcessing().remove(requestId);
                return result;
            }
            else{
                cacheInvoices.getRequestIdsWaitingExportInProcessing().remove(requestId);
                log.info("request id: {} status: {} govCode: {}",requestId, request.getStatus(), request.getGovInvoiceCode());
                if (InvoiceRequestStatus.EXPORT_GOV_DONE.equals(request.getStatus()) && StringUtils.hasText(request.getGovInvoiceCode())){
                    response.setContent(true);
                }
                else{
                    response.setContent(false);
                    response.setErrorCode(OpesStatusCode.BIND_ERROR);
                    response.appendMessage("request id: "+requestId +" status is: "+request.getStatus() +" govCode: "+request.getGovInvoiceCode());
                }
            }

        }
        else{
            log.info("request not found: {}",requestId);
            response.setContent(false);
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.appendMessage("request not found: "+requestId);
        }
        return response;
    }

    public OpesResponseDto<Boolean> checkDownloadInvoicePdfFile(KafkaInternalInvoiceTask task) {
        return checkDownloadInvoicePdfFile(task.getRequestId(), false);
    }

    @Override
    public OpesResponseDto<Boolean> checkDownloadInvoicePdfFile(Long requestId, boolean force) {
        OpesResponseDto<Boolean> response = new OpesResponseDto<>();
        var requestCheck = invoiceRequestRepo.findById(requestId);
        if (requestCheck.isPresent()) {
            var request = requestCheck.get();
            if (force || ((InvoiceRequestStatus.EXPORT_GOV_DONE.equals(request.getStatus())
                        || InvoiceRequestStatus.EMAIL_DONE.equals(request.getStatus()))
                    && !StringUtils.hasText(request.getInvoiceFileUrl()))) {
                return vendorInvoiceService.downloadInvoicePdfFile(requestCheck.get());
            } else {
                log.info("request id: {} status: {} file: {}", requestId, request.getStatus(), request.getInvoiceFileUrl());
                if (InvoiceRequestStatus.EXPORT_GOV_DONE.equals(request.getStatus()) && StringUtils.hasText(request.getInvoiceFileUrl())) {
                    response.setContent(true);
                } else {
                    response.setContent(false);
                    response.setErrorCode(OpesStatusCode.BIND_ERROR);
                    response.appendMessage("request id: "+requestId +" status is: "+request.getStatus() +" fileUrl: "+request.getInvoiceFileUrl());
                }

            }

        }
        else{
            log.info("request not found: {}",requestId);
            response.setContent(false);
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.appendMessage("request not found: "+requestId);
        }
        return response;
    }
}
