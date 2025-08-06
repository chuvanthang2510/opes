package vn.com.opes.invoices.costs;


import org.springframework.util.StringUtils;

public final class InvoiceTransactionType {
    public static final String export = "export";
    public static final String adjust = "adjust";
    public static final String replace = "replace";
    public static final String explain = "explain";
    public static final String cancel = "cancel";
    public static final String onHolding = "onHolding";
    public static final String directCancel = "direct_cancel";
    private static final String direct = "direct";

    public static boolean isExport(String input){
        return export.equals(input);
    }

    public static boolean isAdjust(String input){
        return adjust.equals(input);
    }

    public static boolean isCancel(String input){
        return cancel.equals(input) || directCancel.equals(input);
    }
    public static boolean isDirectCancel(String input){
        return directCancel.equals(input);
    }

    public static boolean isDirectTrans(String input){
        return StringUtils.hasText(input) && input.startsWith(direct);
    }
}
