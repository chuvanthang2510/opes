package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceExportDetailDto {
    private PaymentDetailDto paymentDetail;
    private String polNo;
    private String goodCode;
    private String progCode;
    private String progName;
    private Instant polEffectiveDate;
    private Instant polExpireDate;
    private Map<String, PolCoverageDto> coverages;
    private List<ProgCoverageDto> progCoverages;
    private List<CoInsuranceDto> coInsurances;

//    public InvoiceExportDetailDto(String goodCode, PolPaymentDetailDto detail){
//        this.paymentDetail = detail;
//        this.goodCode = goodCode;
//    }
}
