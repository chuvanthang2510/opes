package vn.com.opes.invoices.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.com.opes.invoices.dao.domain.PaymentPolCoverage;


@Setter
@Getter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PolCoverageDto{
    protected Long polSumId;
    private Long polCovFee;
    private Long polCovFeeVat;
    private Long discountAmount;
    private String polCovUnit;
    private Long polCovValue;
    private Long polCovValueMax;
    private String polCovCode;
    private String title;
    private Long vatRate;
    private Long total;
    private Long amount;
    private String discountFinanceType;
    private String discountInvoiceNote;

    public PolCoverageDto(PaymentPolCoverage other){
        this.polSumId = other.getPolSumId();
        this.polCovCode = other.getCovCode();
        this.polCovFee = other.getFee();
        this.polCovFeeVat = other.getFeeWithVat();
        this.vatRate = other.getVatRate();
        this.discountAmount = other.getDiscountAmount();
        this.title = other.getTitle();
        this.total = other.getTotal();
        this.amount = other.getAmount();
        this.discountFinanceType = other.getDiscountFinanceType();
        this.discountInvoiceNote = other.getDiscountInvoiceNote();
    }
}
