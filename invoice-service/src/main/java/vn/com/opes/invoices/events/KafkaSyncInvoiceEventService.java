package vn.com.opes.invoices.events;


import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.com.opes.integration.kafka.service.KafkaProducerClient;
import vn.com.opes.invoices.service.InvoiceTask04EmailSender;

import javax.annotation.PostConstruct;


@Slf4j
@Component
public class KafkaSyncInvoiceEventService {

    @Value("${opes.kafka.producer.invoice-event-sync}")
    String kafkaSyncTopic;

    @Autowired
    private KafkaProducerClient kafkaProducerClient;

    @Autowired
    private EventBus eventBusInvoiceIssue;

    @PostConstruct
    public void init(){
        eventBusInvoiceIssue.register(this);
    }

    @Subscribe
    public void subMessage(InvoiceRequestEvent requestEventDto){
//        kafkaProducerClient.sendMessage(kafkaSyncTopic, requestEventDto);
    }

}
