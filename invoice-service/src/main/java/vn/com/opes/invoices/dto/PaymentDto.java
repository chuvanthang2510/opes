package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.com.opes.invoices.dao.domain.Payment;

import javax.persistence.Column;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;


@Setter
@Getter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentDto {
    protected Long id;
    private Instant insertTime;
    private String insertBy;
    private String invoiceGoodCode;
    private Long requestId;
    private Long totalFee;
    private Long chargeAmount;
    private Long discountAmount;
    private String discountCode;
    private PaymentBuyerDto buyer;
    private final List<PaymentDetailDto> details = new ArrayList<>();

    public PaymentDto(Payment other){
        this.id = other.getId();
        this.insertTime = other.getInsertTime();
        this.insertBy = other.getInsertBy();
        this.invoiceGoodCode = other.getInvoiceGoodCode();
        this.requestId = other.getRequestId();
        this.totalFee = other.getTotalFee();
        this.chargeAmount = other.getChargeAmount();
        this.discountAmount = other.getDiscountAmount();
        this.discountCode = other.getDiscountCode();
    }
}
