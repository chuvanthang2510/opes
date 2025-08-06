package vn.com.opes.invoices.service;

public class GrossValues {
    public long grossValue = 0;
    public long grossValue0 = 0;
    public long grossValue5 = 0;
    public long grossValue10 = 0;

    public long vat5 = 0;
    public long vat10 = 0;

    public long totalAmount = 0;

    public long sumGross() {
        return grossValue + grossValue0 + grossValue5 + grossValue10;
    }

    public long sumVat() {
        return vat5 + vat10;
    }
}
