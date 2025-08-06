package vn.com.opes.invoices.costs;

import lombok.AllArgsConstructor;
import lombok.Getter;
import vn.com.opes.invoices.dao.domain.InvoiceRequestAdjustment;

@AllArgsConstructor
public enum EmailType {
    PUBLISHING("PUB"),
    MODIFICATION("MOD"),
    TERMINATION("TERM"),
    UNCHANGED_FEE_MODIFICATION("UNCHANGED_FEE");

    @Getter
    String value;

    public static EmailType of(InvoiceRequestAdjustment invoiceRequestAdjustment) {
        if (invoiceRequestAdjustment == null) {
            return EmailType.PUBLISHING;
        } else if (InvoiceRequestType.isTerminateInvoice(invoiceRequestAdjustment.getAdjustInvReqType())) {
            return EmailType.TERMINATION;
        } else if (InvoiceRequestType.isChangedFeeInvoice(invoiceRequestAdjustment.getAdjustInvReqType())) {
            return EmailType.MODIFICATION;
        } else {
            return EmailType.UNCHANGED_FEE_MODIFICATION;
        }
    }

}
