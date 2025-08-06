package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PolicyDetailDto {
    private String polChannel;
    private String goodCode;
    private String discountCode;
    private String polBuyerName;
    private Integer polSumId;
    private String polAmount;
    private String polProgCode;
    private String polStatus;
    private String polNo;
    private Instant polPaymentDate;
    private Instant polPurchaseDate;
}
