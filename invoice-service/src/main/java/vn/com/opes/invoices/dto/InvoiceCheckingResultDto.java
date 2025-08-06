package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceCheckingResultDto {
    private boolean canExport = false;
    private boolean exited = false;
    private List<InvoiceExportDto> payments;
    private List<InvoiceRequestDto> invoiceRequests;
}
