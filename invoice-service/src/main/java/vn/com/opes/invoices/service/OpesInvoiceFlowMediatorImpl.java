package vn.com.opes.invoices.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import vn.com.opes.integration.policies.dto.kafka.KafkaPolicyInvoiceDto;
import vn.com.opes.invoices.flow.OpesInvoiceFlowMediator;
import vn.com.opes.invoices.flow.steps.*;
import vn.com.opes.microbase.payload.OpesResponseDto;

import javax.annotation.PostConstruct;

@Service
@Slf4j
public class OpesInvoiceFlowMediatorImpl implements OpesInvoiceFlowMediator {

    private InvoiceReceiver invoiceReceiver;
    private InvoiceTaskExporter invoiceTaskExporter;
    private InvoiceTaskUpdater invoiceTaskUpdater;
    private InvoiceTaskFileDownloader invoiceFileDownloader;
    private InvoiceTaskEmailSender invoiceTaskEmailSender;
    private InvoiceTaskGovInform invoiceTaskGovInform;


    public OpesInvoiceFlowMediatorImpl(OpesInvoiceFlowFactory invoiceFlowFactory) {
        this.invoiceReceiver = invoiceFlowFactory.getInvoiceReceiver();
        this.invoiceTaskExporter = invoiceFlowFactory.getInvoiceTaskExporter();
        this.invoiceTaskUpdater = invoiceFlowFactory.getInvoiceTaskUpdater();
        this.invoiceFileDownloader = invoiceFlowFactory.getInvoiceFileDownloader();
        this.invoiceTaskEmailSender = invoiceFlowFactory.getInvoiceTaskEmailSender();
        this.invoiceTaskGovInform = invoiceFlowFactory.getInvoiceTaskGovInform();
    }

    @Override
    public OpesResponseDto saveDataAndDeferRequest(KafkaPolicyInvoiceDto kafkaInvoiceReq) {
        return invoiceReceiver.requestExport(kafkaInvoiceReq);
    }

    @Override
    public OpesResponseDto delegateToPartner(Long requestId) {
        return invoiceTaskExporter.exportInvoice(requestId, false);
    }


    @Override
    public OpesResponseDto checkInvoiceStatusOnPartner(Long requestId) {
        var result = invoiceTaskUpdater.checkCQTStatus(requestId, false);
        if (result.getContent() != null && result.getContent()) {
            downloadInvoiceFile(requestId);
        }

        return result;
    }

    @Override
    public OpesResponseDto downloadInvoiceFile(Long requestId) {
        return invoiceFileDownloader.checkDownloadInvoicePdfFile(requestId, false);
    }

    @Override
    public OpesResponseDto sendEmailToCustomer(Long requestId) {
        return invoiceTaskEmailSender.sendMailInvoiceToCustomer(requestId, false);
    }

    @Override
    public OpesResponseDto confirmGovInvoice(Long requestId) {
        return invoiceTaskGovInform.informGovInvoice(requestId, false);
    }
}
