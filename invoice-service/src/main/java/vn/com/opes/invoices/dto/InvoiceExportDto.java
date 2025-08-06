package vn.com.opes.invoices.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceExportDto {
    private String channel;
    private String goodCode;
    private String discountCode;
    private String installmentCode;
    private String status;
    private Instant receiptDate;
    private Long discountAmount; // giam gia
    private Long chargeAmount; // tong thanh toan bao gom VAT sau khi tru giam gia
    private Long totalAmount; // tong don hang gom VAT truoc khi giam gia
    private List<InvoiceExportDetailDto> details;
}
