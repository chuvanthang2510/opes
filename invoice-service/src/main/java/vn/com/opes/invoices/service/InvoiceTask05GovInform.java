package vn.com.opes.invoices.service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.dao.repos.InvoiceGovInformRepo;
import vn.com.opes.invoices.flow.steps.InvoiceTaskGovInform;
import vn.com.opes.invoices.kafka.KafkaInternalInvoiceTask;
import vn.com.opes.invoices.service.vendors.impl.VendorInvoiceService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class InvoiceTask05GovInform implements InvoiceTaskGovInform {
    @Autowired
    private CacheInvoices cacheInvoices;

    @Autowired
    private InvoiceGovInformRepo invoiceGovInformRepo;

    @Autowired
    private VendorInvoiceService vendorInvoiceService;

    public OpesResponseDto<Boolean> informGovInvoice(KafkaInternalInvoiceTask task){
        return informGovInvoice(task.getRequestId(), false);
    }

    @Override
    public OpesResponseDto<Boolean> informGovInvoice(Long requestId, boolean force) {
        OpesResponseDto<Boolean> response = new OpesResponseDto<>();
        if (cacheInvoices.getRequestIdsWaitingGovInProcessing().contains(requestId)){
            response.setErrorCode(OpesStatusCode.BIND_ERROR);
            response.appendMessage("there is a processing with requestId: "+requestId);
            return response;
        }

        cacheInvoices.getRequestIdsWaitingGovInProcessing().add(requestId, 3, TimeUnit.MINUTES);
        var govInformCheck = invoiceGovInformRepo.findById(requestId);
        if (govInformCheck.isPresent()) {
            var govInform = govInformCheck.get();
            if (force
                    || InvoiceRequestStatus.EXPORT_PROCESSING.equals(govInform.getStatus())
                    || InvoiceRequestStatus.GOV_INFORM_PROCESSING.equals(govInform.getStatus())
            ) {
                var result = vendorInvoiceService.impGovInformInvoice(govInform);
                cacheInvoices.getRequestIdsWaitingGovInProcessing().remove(requestId);
                return result;
            }
            else{
                cacheInvoices.getRequestIdsWaitingGovInProcessing().remove(requestId);
                log.info("request id: {} status: {} govCode: {}",requestId, govInform.getStatus(), govInform.getGovInformResult());
                if (InvoiceRequestStatus.EXPORT_GOV_DONE.equals(govInform.getStatus()) && StringUtils.hasText(govInform.getGovInformResult())){
                    response.setContent(true);
                }
                else{
                    response.setContent(false);
                    response.setErrorCode(OpesStatusCode.BIND_ERROR);
                    response.appendMessage("request id: "+requestId +" status is: "+govInform.getStatus() +" govCode: "+govInform.getGovInformResult());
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
