package vn.com.opes.invoices.flow;

import vn.com.opes.invoices.flow.steps.*;

public interface InvoiceFlowFactory {
    InvoiceReceiver getInvoiceReceiver();

    InvoiceTaskExporter getInvoiceTaskExporter();

    InvoiceTaskUpdater getInvoiceTaskUpdater();

    InvoiceTaskFileDownloader getInvoiceFileDownloader();

    InvoiceTaskEmailSender getInvoiceTaskEmailSender();

    InvoiceTaskGovInform getInvoiceTaskGovInform();
}
