package vn.com.opes.invoices.kafka;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
public class KafkaInternalInvoiceTask  implements Serializable {
    private Long requestId;
    private String currentStatus;
}
