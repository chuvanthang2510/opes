package vn.com.opes.invoices.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.com.opes.invoices.dao.domain.VnptInvProduct;

@Getter
@NoArgsConstructor
public class VnptInvProductDto {
    private Long id;
    private Long invoiceId;
    private Long requestId;
    private String remark;
    private Integer code;
    private String prodName;
    private String prodUnit;
    private Integer prodQuantity;
    private Long total;
    private Integer vatRate;
    private Long vatAmount;
    private Long amount;
    private Long discountAmount;
    private Long prodPrice;
    private String extra1;

    public VnptInvProductDto(VnptInvProduct other){
        this.id = other.getId();
        this.invoiceId = other.getInvoiceId();
        this.requestId = other.getRequestId();
        this.remark = other.getRemark();
        this.code = other.getCode();
        this.prodName = other.getProdName();
        this.prodUnit = other.getProdUnit();
        this.prodQuantity = other.getProdQuantity();
        this.total = other.getTotal();
        this.vatRate = other.getVatRate();
        this.vatAmount = other.getVatAmount();
        this.amount = other.getAmount();
        this.discountAmount = other.getDiscountAmount();
        this.prodPrice = other.getProdPrice();
        this.extra1 = other.getExtra1();
    }
}
