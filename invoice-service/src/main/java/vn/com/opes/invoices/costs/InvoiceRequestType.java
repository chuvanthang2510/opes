package vn.com.opes.invoices.costs;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.util.StringUtils;

@Getter
@AllArgsConstructor
public enum InvoiceRequestType {
    INV_ORG("INV_ORG", InvoiceTransactionType.export,"INV","Hoá đơn gốc"),
    INV_MOD_ORG("INV_MOD_ORG",InvoiceTransactionType.export,"INV","Điều chỉnh cho hợp đồng gốc - chưa xuất hoá đơn (thường là trong cùng 1 ngày)"),
    ADJ_UNCHANGED_FEE("ADJ_UNCHANGED_FEE",InvoiceTransactionType.adjust,"UNC", "Điều chỉnh hoá đơn gốc - không tăng/giảm phí - bb điều chỉnh"),
    INV_TER_REFUND("INV_TER_REFUND",InvoiceTransactionType.adjust, "TED","Điều chỉnh giảm phí hoá đơn gốc ( huỷ hợp đồng, trả lại tiền) - bb điều chỉnh"),
    ADJ_INCR_FEE("ADJ_INCR_FEE",InvoiceTransactionType.adjust,"INC","Điều chỉnh hoá đơn gốc - tăng phí (sđbs làm tăng phí) - bb điều chỉnh"),
    ADJ_DECR_FEE("ADJ_DECR_FEE",InvoiceTransactionType.adjust,"DEC","Điều chỉnh hoá đơn gốc - giảm phí (sđbs làm giảm phí) - bb điều chỉnh "),
    CANCEL_INVOICE("CANCEL_INVOICE",InvoiceTransactionType.cancel,"TER","HUỶ hoá đơn gốc - bb huỷ hoá đơn"),
    ON_HOLDING_INVOICE("ON_HOLDING_INVOICE",InvoiceTransactionType.onHolding,"ONH","Hold hóa đơn bổ sung của idit")
    ;

    final String value;
    final String transaction;
    final String fileAdjustPrefix;
    final String description;


    public static boolean isAttachedWarning(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && !ADJ_UNCHANGED_FEE.getValue().equals(invRequestType)
                && !INV_ORG.getValue().equals(invRequestType);
    }

    public static boolean isAttachedDoc(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && !INV_ORG.getValue().equals(invRequestType);
    }

    public static boolean isIncrFeeInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType) && ADJ_INCR_FEE.getValue().equals(invRequestType);
    }

    public static boolean isDecrFeeInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (ADJ_DECR_FEE.getValue().equals(invRequestType)
                || INV_TER_REFUND.getValue().equals(invRequestType)
        );
    }

    public static boolean isChangedFeeInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (ADJ_INCR_FEE.getValue().equals(invRequestType) || ADJ_DECR_FEE.getValue().equals(invRequestType));
    }

    public static boolean isNeedToSendOutInvoiceData(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (!ADJ_UNCHANGED_FEE.getValue().equals(invRequestType)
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

    public static boolean isCancelInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (CANCEL_INVOICE.getValue().equals(invRequestType)
        );
    }

    public static boolean isTerminateInvoice(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (InvoiceRequestType.CANCEL_INVOICE.getValue().equals(invRequestType) || InvoiceRequestType.INV_TER_REFUND.getValue().equals(invRequestType)
        );
    }

    public static boolean isOrgInvoice(String invRequestType) {
        return StringUtils.isEmpty(invRequestType)
                || INV_ORG.getValue().equals(invRequestType)
                || INV_MOD_ORG.getValue().equals(invRequestType);
    }

    public static boolean isByPassCheckPaymentDate(String invRequestType) {
        return StringUtils.hasText(invRequestType)
                && (ADJ_INCR_FEE.getValue().equals(invRequestType)
                || ADJ_DECR_FEE.getValue().equals(invRequestType)
                || INV_TER_REFUND.getValue().equals(invRequestType)
                || INV_ORG.getValue().equals(invRequestType)
                || INV_MOD_ORG.getValue().equals(invRequestType)
                || ADJ_UNCHANGED_FEE.getValue().equals(invRequestType)
                || CANCEL_INVOICE.getValue().equals(invRequestType)

        );
    }
}
