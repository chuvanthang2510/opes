package vn.com.opes.invoices.kafka;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.flow.OpesInvoiceFlowMediator;
import vn.com.opes.invoices.flow.steps.InvoiceTaskSubmitter;
import vn.com.opes.microbase.message.OpesMessage;


@Slf4j
@Component
@AllArgsConstructor
public class KafkaConsumerInvoiceInternal {


    private final ObjectMapper objectMapper;
    private final InvoiceTaskSubmitter invoiceTask01SubmitService;
    private final OpesInvoiceFlowMediator opesInvoiceFlowMediator;


    @SneakyThrows
    @Transactional
    @KafkaListener(topics = InvoiceRequestStatus.topic_invoice_internal_gov_inform, groupId = "${spring.application.name}")
    public void listenerToInternalGovInform(String message, Acknowledgment acknowledgment) {
        log.info("[KafkaListener] topic_invoice_internal_submission Received Message topic: {}", message);
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try {
            var taskMessage = objectMapper.readValue(message, new TypeReference<OpesMessage<KafkaInternalInvoiceTask>>() {
            });
            ;
            acknowledgment.acknowledge();
            if (taskMessage.getContent() != null) {
                var invoiceTask = taskMessage.getContent();
//                var result = invoiceTask05GovInform.informGovInvoice(invoiceTask);
                var result = opesInvoiceFlowMediator.confirmGovInvoice(invoiceTask.getRequestId());
                if (!result.isSuccess()) {
                    log.error("[KafkaListener] Error Message topic detail: {}", result.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }
    }


    @SneakyThrows
    @Transactional
    @KafkaListener(topics = InvoiceRequestStatus.topic_invoice_internal_submission, groupId = "${spring.application.name}")
    public void listenerToInternalSubmission(String message, Acknowledgment acknowledgment) {
        log.info("[KafkaListener] topic_invoice_internal_submission Received Message topic: {}", message);
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try {
            var taskMessage = objectMapper.readValue(message, new TypeReference<OpesMessage<KafkaInternalInvoiceTask>>() {
            });
            ;
            acknowledgment.acknowledge();
            if (taskMessage.getContent() != null) {
                var invoiceTask = taskMessage.getContent();
                var result = invoiceTask01SubmitService.submitInvoiceToExport(invoiceTask.getRequestId(), false);
                if (!result.isSuccess()) {
                    log.error("[KafkaListener] Error Message topic detail: {}", result.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }
    }


    /**
     * @param message
     * @param acknowledgment
     * @see vn.com.opes.invoices.jobs.ScheduleDbScanning#jobScanning
     */
    @SneakyThrows
    @Transactional
    @KafkaListener(topics = InvoiceRequestStatus.topic_invoice_internal_export, groupId = "${spring.application.name}")
    public void listenerToInternalExport(String message, Acknowledgment acknowledgment) {
        log.info("[KafkaListener] topic_invoice_internal_export Received Message topic: {}", message);
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try {
            var taskMessage = objectMapper.readValue(message, new TypeReference<OpesMessage<KafkaInternalInvoiceTask>>() {
            });
            ;
            acknowledgment.acknowledge();
            if (taskMessage.getContent() != null) {
                var invoiceTask = taskMessage.getContent();
//                var result = invoiceTask02ExportService.exportInvoice(invoiceTask);
                var result = opesInvoiceFlowMediator.delegateToPartner(invoiceTask.getRequestId());
                if (!result.isSuccess()) {
                    log.error("[KafkaListener] Error Message topic detail: {}", result.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }

    }


    @SneakyThrows
    @Transactional
    @KafkaListener(topics = InvoiceRequestStatus.topic_invoice_internal_export_gov, groupId = "${spring.application.name}")
    public void listenerToInternalExportGov(String message, Acknowledgment acknowledgment) {
        log.info("[KafkaListener] topic_invoice_internal_export_gov Received Message topic: {}", message);
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try {
            var taskMessage = objectMapper.readValue(message, new TypeReference<OpesMessage<KafkaInternalInvoiceTask>>() {
            });
            acknowledgment.acknowledge();
            if (taskMessage.getContent() != null) {
                var invoiceTask = taskMessage.getContent();
//                var result = invoiceTask03UpdateService.checkCQTStatus(invoiceTask);
                var result = opesInvoiceFlowMediator.checkInvoiceStatusOnPartner(invoiceTask.getRequestId());
                if (!result.isSuccess()) {
                    log.error("[KafkaListener] Error Message topic detail: {}", result.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }
    }

    @SneakyThrows
    @Transactional
    @KafkaListener(topics = InvoiceRequestStatus.topic_invoice_internal_download_pdf, groupId = "${spring.application.name}")
    public void listenerToInternalDownloadPdf(String message, Acknowledgment acknowledgment) {
        log.info("[KafkaListener] topic_invoice_internal_download_pdf Received Message topic: {}", message);
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try {
            var taskMessage = objectMapper.readValue(message, new TypeReference<OpesMessage<KafkaInternalInvoiceTask>>() {
            });
            ;
            acknowledgment.acknowledge();
            if (taskMessage.getContent() != null) {
                var invoiceTask = taskMessage.getContent();
                var result = opesInvoiceFlowMediator.downloadInvoiceFile(invoiceTask.getRequestId());
                if (!result.isSuccess()) {
                    log.error("[KafkaListener] Error Message topic detail: {}", result.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }
    }

    @SneakyThrows
    @Transactional
    @KafkaListener(topics = InvoiceRequestStatus.topic_invoice_internal_send_email, groupId = "${spring.application.name}")
    public void listenerToInternalSendEmail(String message, Acknowledgment acknowledgment) {
        log.info("[KafkaListener] topic_invoice_internal_send_email Received Message topic: {}", message);
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try {
            var taskMessage = objectMapper.readValue(message, new TypeReference<OpesMessage<KafkaInternalInvoiceTask>>() {
            });
            acknowledgment.acknowledge();
            if (taskMessage.getContent() != null) {
                var invoiceTask = taskMessage.getContent();
//                var result = invoiceTask04EmailSender.sendMailInvoiceToCustomer(invoiceTask);
                var result = opesInvoiceFlowMediator.sendEmailToCustomer(invoiceTask.getRequestId());
                if (!result.isSuccess()) {
                    log.error("[KafkaListener] Error Message topic detail: {}", result.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }
    }

    @SneakyThrows
    @Transactional
    @KafkaListener(topics = InvoiceRequestStatus.topic_invoice_internal_download_pdf_recover, groupId = "${spring.application.name}")
    public void listenerToInternalDownloadPdfRecover(String message, Acknowledgment acknowledgment) {
        log.info("[KafkaListener] topic_invoice_internal_download_pdf_recover Received Message topic: {}", message);
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        try {
            var taskMessage = objectMapper.readValue(message, new TypeReference<OpesMessage<KafkaInternalInvoiceTask>>() {
            });
            ;
            acknowledgment.acknowledge();
            if (taskMessage.getContent() != null) {
                var invoiceTask = taskMessage.getContent();
                var result = opesInvoiceFlowMediator.downloadInvoiceFile(invoiceTask.getRequestId());
                if (!result.isSuccess()) {
                    log.error("[KafkaListener] Error Message topic detail: {}", result.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("[KafkaListener] Error Message topic detail: " + e.getMessage());
            log.error(e.getMessage(), e);
        }
    }
}
