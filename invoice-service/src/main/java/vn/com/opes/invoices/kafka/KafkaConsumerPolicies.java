package vn.com.opes.invoices.kafka;

import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.com.opes.integration.policies.com.KafkaMessagePolicyReader;
import vn.com.opes.invoices.events.InvoiceRequestEvent;
import vn.com.opes.invoices.events.PublisherService;
import vn.com.opes.invoices.flow.OpesInvoiceFlowMediator;

import java.time.Instant;

@Slf4j
@Component
@AllArgsConstructor
public class KafkaConsumerPolicies {
    public final KafkaMessagePolicyReader kafkaMessagePolicyReader;
    private final PublisherService publisherService;
    private final OpesInvoiceFlowMediator invoiceFlowMediator;

    @SneakyThrows
    @Transactional
    @KafkaListener(topics = "${opes.kafka.consumer.topic-export-invoice}", groupId = "${spring.application.name}")
    public void listenSyncUpPolicy(String message, Acknowledgment acknowledgment) {
        log.info("policy_export_invoice Message topic: {}", message);
        try {
            var policyInvoiceEventDto = kafkaMessagePolicyReader.readPolicyInvoiceMessage(message);
            acknowledgment.acknowledge();
            if (policyInvoiceEventDto.getContent() != null) {
                var policyInvoiceInfo = policyInvoiceEventDto.getContent();
                var res = invoiceFlowMediator.saveDataAndDeferRequest(policyInvoiceInfo);

                if (!res.isSuccess()) {
                    publisherService.publishEvent(InvoiceRequestEvent.builder()
                            .goodCode(policyInvoiceInfo.getGoodCode())
                            .event(InvoiceRequestEvent.Event.REJECT.getValue())
                            .eventDate(Instant.now())
                            .build());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }
    }
}
