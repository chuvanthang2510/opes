package vn.com.opes.invoices.kafka;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class KafkaInternalInvoiceTopic {
    private String topic;
    private String failKafkaStatus;
    private Long executionCounter;
    private KafkaInternalInvoiceTask message;
}
