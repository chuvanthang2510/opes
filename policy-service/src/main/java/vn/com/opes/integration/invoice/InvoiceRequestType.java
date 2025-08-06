package vn.com.opes.integration.invoice;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.util.StringUtils;

@AllArgsConstructor
public enum InvoiceRequestType {
    INV_ORG("INV_ORG"),
    INV_MOD_ORG("INV_MOD_ORG"),
    INV_TER_REFUND("INV_TER_REFUND"),
    ADJ_UNCHANGED_FEE("ADJ_UNCHANGED_FEE"),
    ADJ_INCR_FEE("ADJ_INCR_FEE"),
    ADJ_DECR_FEE("ADJ_DECR_FEE");

    @Getter
    String value;

    public static boolean isIncrFeeInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType) && ADJ_INCR_FEE.getValue().equals(invRequestType);
    }

    public static boolean isDecrFeeInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType) && ADJ_DECR_FEE.getValue().equals(invRequestType);
    }

    public static boolean isRefundInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType) && INV_TER_REFUND.getValue().equals(invRequestType);
    }

    public static boolean isModifiedFeeInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (ADJ_INCR_FEE.getValue().equals(invRequestType)
                || ADJ_DECR_FEE.getValue().equals(invRequestType)
                || INV_TER_REFUND.getValue().equals(invRequestType)
        );
    }

    public static boolean isModifiedInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (ADJ_INCR_FEE.getValue().equals(invRequestType)
                || ADJ_DECR_FEE.getValue().equals(invRequestType)
                || INV_TER_REFUND.getValue().equals(invRequestType)
                || ADJ_UNCHANGED_FEE.getValue().equals(invRequestType)
        );
    }
}
