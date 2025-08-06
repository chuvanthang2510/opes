package vn.com.opes.invoices.kafka;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class KafkaInvoiceErrorDto {
    private String goodCode;
    private String polNo;
    private String message;
}
