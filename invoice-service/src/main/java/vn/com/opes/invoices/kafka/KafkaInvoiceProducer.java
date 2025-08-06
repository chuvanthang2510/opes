package vn.com.opes.invoices.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import vn.com.opes.integration.kafka.service.KafkaProducerClient;


@Slf4j
@Service
public class KafkaInvoiceProducer {
    @Autowired
    private KafkaProducerClient kafkaProducerClient;

    private final static String invoice_export_error = "invoice_export_error";

    public void sendInvoiceReceive(){

    }

    public void sendInvoiceError(String goodCode, String polNo, String errorMessage){
        kafkaProducerClient.sendMessage(invoice_export_error,new KafkaInvoiceErrorDto(goodCode, polNo, errorMessage));
    }
}
