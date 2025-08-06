package vn.com.opes.invoices.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PayExportInvoiceDto {
    private String progCode;
    private String polNo;
    private String goodCode;
    private PaymentBuyerDto invoice;
}
