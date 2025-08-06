package vn.com.opes.invoices.kafka;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
public class KafkaInvoiceStatusDto implements Serializable{
    private String status;
    private String goodCode;
    private Long requestId;
    private KafkaInvoiceBuyer buyer;

    @Getter
    @Setter
    @AllArgsConstructor
    public static class KafkaInvoiceBuyer implements Serializable {
        private String invoiceCompanyName;
        private String invoiceTaxCode;
        private String invoiceBuyerName;
        private String invoiceAddress;
        private String invoiceEmail;
        private String invoicePhone;

        public KafkaInvoiceBuyer(){

        }
    }

}
