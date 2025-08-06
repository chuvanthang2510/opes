package vn.com.opes.integration.invoice;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class InvoiceRequestDto {
    private Long id;
    private Instant exportDate;
    private String invoiceGoodCode;
    private String polNo;
    private String accessCode;
    private String status;
    private String invoiceSerial;
    private String invoiceNo;
}
