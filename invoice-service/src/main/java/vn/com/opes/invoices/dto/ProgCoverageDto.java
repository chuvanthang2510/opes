package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProgCoverageDto {
    private String covCode;
    @Setter
    private Double covFee;

    @Setter
    private Double covFeeWithVat;
    private Double covValue;
    private Double covValueMax;
    private String covUnit;
    private String covTitle;
    private String covFeeFlag;
    private String covAmountFlag;
    private String covDescription;
    private String covFeeInfo;
    private String covValueInfo;
    private Double covVatRate;
    private String covInvoiceProdName;
    private Boolean covInvoiceExport;
    private Integer covSortOrderNo;
    private Boolean covInvoiceAdjustFee;
    private String covLineCode;
}
