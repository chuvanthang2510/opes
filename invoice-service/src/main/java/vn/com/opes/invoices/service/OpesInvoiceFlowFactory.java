package vn.com.opes.invoices.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import vn.com.opes.invoices.flow.InvoiceFlowFactory;
import vn.com.opes.invoices.flow.steps.*;

@Service
public class OpesInvoiceFlowFactory implements InvoiceFlowFactory {
    @Autowired
    private InvoiceReceiverService invoiceReceiver;
    @Autowired
    private InvoiceTask02ExportService invoiceTaskExporter;
    @Autowired
    private InvoiceTask03UpdateService invoiceTaskUpdaterAndDownloader;
    @Autowired
    private InvoiceTask04EmailSender invoiceTaskEmailSender;
    @Autowired
    private InvoiceTask05GovInform invoiceTaskGovInform;

    @Override
    public InvoiceReceiver getInvoiceReceiver() {
        return invoiceReceiver;
    }

    @Override
    public InvoiceTaskExporter getInvoiceTaskExporter() {
        return invoiceTaskExporter;
    }

    @Override
    public InvoiceTaskUpdater getInvoiceTaskUpdater() {
        return invoiceTaskUpdaterAndDownloader;
    }

    @Override
    public InvoiceTaskFileDownloader getInvoiceFileDownloader() {
        return invoiceTaskUpdaterAndDownloader;
    }

    @Override
    public InvoiceTaskEmailSender getInvoiceTaskEmailSender() {
        return invoiceTaskEmailSender;
    }

    @Override
    public InvoiceTaskGovInform getInvoiceTaskGovInform() {
        return invoiceTaskGovInform;
    }
}
