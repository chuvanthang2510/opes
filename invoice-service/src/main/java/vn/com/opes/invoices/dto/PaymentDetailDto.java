package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.com.opes.invoices.dao.domain.PaymentDetail;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentDetailDto {
    protected Long id;
    private Instant insertTime;
    private String insertBy;
    private String polNo;
    private String progCode;
//    private Long polTotalFee;
    private Long chargeAmount;
    private Long amount;

    private Long finalChargeAmount;
    private String invoiceGoodCode;
    private String description;
    private Instant polExpiredDate;
    private Instant polEffectiveDate;
    private Long polSumId;
    private Long discountAmount;
    private String discountCode;

    private List<PolCoverageDto> coverages;

    private List<CoInsuranceDto> coInsurances;


    public PaymentDetailDto(PaymentDetail other) {
        this.id = other.getId();
        this.insertTime = other.getInsertTime();
        this.insertBy = other.getInsertBy();
        this.polNo = other.getPolNo();
        this.progCode = other.getProgCode();
//        this.polTotalFee = other.getPolTotalFee();
        this.chargeAmount = other.getChargeAmount();
        this.amount = other.getAmount();
        this.finalChargeAmount = other.getFinalChargeAmount();
        this.invoiceGoodCode = other.getInvoiceGoodCode();
        this.description = other.getDescription();
        this.polEffectiveDate = other.getPolEffectiveDate();
        this.polExpiredDate = other.getPolExpiredDate();
        this.polSumId = other.getPolSumId();
        this.discountAmount = other.getPolDiscountAmount();
        this.discountCode = other.getPolDiscountCode();

    }
}
