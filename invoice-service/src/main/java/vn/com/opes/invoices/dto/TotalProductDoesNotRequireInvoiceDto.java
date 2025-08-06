package vn.com.opes.invoices.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
public class TotalProductDoesNotRequireInvoiceDto {

    private Integer id;
    private String name;
    private Long amountBeforeVat;
    private Long vatAmount;
    private Long amount;
    private Integer status;
    private Date buyingDate;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getAmountBeforeVat() {
        return amountBeforeVat;
    }

    public void setAmountBeforeVat(Long amountBeforeVat) {
        this.amountBeforeVat = amountBeforeVat;
    }

    public Long getVatAmount() {
        return vatAmount;
    }

    public void setVatAmount(Long vatAmount) {
        this.vatAmount = vatAmount;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getBuyingDate() {
        return buyingDate;
    }

    public void setBuyingDate(Date buyingDate) {
        this.buyingDate = buyingDate;
    }

    public TotalProductDoesNotRequireInvoiceDto(Integer id, String name, Long amountBeforeVat, Long vatAmount, Long amount, Integer status, Date buyingDate) {
        this.id = id;
        this.name = name;
        this.amountBeforeVat = amountBeforeVat;
        this.vatAmount = vatAmount;
        this.amount = amount;
        this.status = status;
        this.buyingDate = buyingDate;
    }
}
