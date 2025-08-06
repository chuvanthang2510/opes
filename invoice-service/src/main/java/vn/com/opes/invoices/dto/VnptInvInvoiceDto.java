package vn.com.opes.invoices.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.com.opes.invoices.dao.domain.VnptInvInvoice;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor
public class VnptInvInvoiceDto {
    private Long id;
    private Long requestId;
    private Long invId;
    private Integer custCode;
    private String custName;
    private String custAddress;
    private String custTaxCode;
    private String buyer;
    private String paymentMethod;
    private String currencyUnit;
    private Long grossValue;
    private Long grossValue0;
    private Long grossValue5;
    private Long vatAmount5;
    private Long vatAmount;
    private Long grossValue10;
    private Long vatAmount10;
    private Long total; // tong tien truoc thue
    private Long amount; // tong tien sau thue
    private String amountInWords;
    private String extra;
    private String extra1;
    private String extra2;
    private Instant arisingDate;
    private Long totalDiscountAmount;
    private Long totalAmount; // tong tien
    private Long totalChargeAmount;
    private final List<VnptInvProductDto> productList = new ArrayList<>();

    public VnptInvInvoiceDto(VnptInvInvoice other){
        this.id = other.getId();
        this.requestId = other.getRequestId();
        this.invId = other.getInvId();
        this.custCode = other.getCustCode();
        this.custName = other.getCustName();
        this.custAddress = other.getCustAddress();
        this.custTaxCode = other.getCustTaxCode();
        this.buyer = other.getBuyer();
        this.paymentMethod = other.getPaymentMethod();
        this.currencyUnit = other.getCurrencyUnit();
        this.grossValue = other.getGrossValue();
        this.grossValue0 = other.getGrossValue0();
        this.grossValue5 = other.getGrossValue5();
        this.vatAmount5 = other.getVatAmount5();
        this.vatAmount = other.getVatAmount();
        this.grossValue10 = other.getGrossValue10();
        this.vatAmount10 = other.getVatAmount10();
        this.total = other.getTotal(); // tong tien truoc thue
        this.amount = other.getAmount(); // tong tien sau thue
        this.amountInWords = other.getAmountInWords();
        this.extra = other.getExtra();
        this.extra1 = other.getExtra1();
        this.extra2 = other.getExtra2();
        this.arisingDate = other.getArisingDate();
        this.totalDiscountAmount = other.getTotalDiscountAmount();
        this.totalAmount = other.getTotalAmount(); // tong tien
        this.totalChargeAmount = other.getTotalChargeAmount();
    }
}
