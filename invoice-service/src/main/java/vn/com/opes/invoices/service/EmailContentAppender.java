package vn.com.opes.invoices.service;

import vn.com.opes.integration.alerts.dto.OfficialEmailDto;
import vn.com.opes.invoices.dao.domain.InvoiceRequest;
import vn.com.opes.invoices.dao.domain.InvoiceRequestAdjustment;
import vn.com.opes.invoices.dao.domain.PaymentBuyer;

public interface EmailContentAppender {
    void appendContent(OfficialEmailDto emailDto,
                       InvoiceRequest invoiceRequest,
                       PaymentBuyer paymentBuyer,
                       InvoiceRequestAdjustment invoiceAdjustment);
}
