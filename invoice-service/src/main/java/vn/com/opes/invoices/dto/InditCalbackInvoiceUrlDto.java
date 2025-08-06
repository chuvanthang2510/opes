package vn.com.opes.invoices.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class InditCalbackInvoiceUrlDto {
    private String consolidatedInstallmentId;
    private String invoiceUrl;
}
