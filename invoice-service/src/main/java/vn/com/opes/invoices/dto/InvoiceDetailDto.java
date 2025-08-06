package vn.com.opes.invoices.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.com.opes.invoices.dao.domain.InvoiceRequest;


@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceDetailDto {
    private boolean exited = false;
    private boolean canExport = true;
    private String generatedSerial;
    private PaymentBuyerDto buyerInfo;
    private InvoiceRequestDto request;

    public InvoiceDetailDto(InvoiceRequest rq){
        this.request = new InvoiceRequestDto(rq, true);
        this.exited = true;
        this.canExport = false;
    }
}
