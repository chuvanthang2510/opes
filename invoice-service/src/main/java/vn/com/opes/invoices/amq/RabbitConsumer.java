//package vn.com.opes.invoices.amq;
//
//
//import com.fasterxml.jackson.core.type.TypeReference;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import lombok.RequiredArgsConstructor;
//import lombok.SneakyThrows;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.amqp.core.Message;
//import org.springframework.amqp.rabbit.annotation.RabbitListener;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//import org.springframework.util.StringUtils;
//import vn.com.opes.instance.monitoring.MonitoringServices;
//import vn.com.opes.integration.amqp.dto.OpesMessageDto;
//import vn.com.opes.invoices.dao.domain.InvoiceRequestError;
//import vn.com.opes.invoices.dao.repos.InvoiceRequestErrorRepo;
//import vn.com.opes.invoices.dto.PayExportInvoiceDto;
//import vn.com.opes.invoices.dto.PaymentBuyerDto;
//import vn.com.opes.invoices.service.InvoicePoliciesService;
//import vn.com.opes.invoices.service.InvoiceReceiverService;
//
//import java.io.IOException;
//import java.time.Instant;
//import java.util.List;
//import java.util.concurrent.Executor;
//
//
//@Slf4j
//@Component
//@RequiredArgsConstructor
//public class RabbitConsumer {
//    private final ObjectMapper objectMapper;
////    private final PolicyTransactionService policyTransactionService;
//
//
//    @Autowired
//    private InvoiceReceiverService invoiceService;
//    @Autowired
//    private InvoiceRequestErrorRepo invoiceRequestErrorRepo;
//    @Autowired
//    private MonitoringServices monitoringServices;
//    @Autowired
//    private InvoicePoliciesService invoicePoliciesService;
//
//    @RabbitListener(queues = "opes.invoice.auto.export")
//    public void invoiceAutoExport(Message message) {
//        TypeReference<OpesMessageDto<PayExportInvoiceDto>> typeRef = new TypeReference<>() {
//        };
//        try {
//            log.info("Receive payment status body: {}", new String(message.getBody()));
//            var amqpMessageDto = objectMapper.readValue(message.getBody(), typeRef);
//
//            if (amqpMessageDto instanceof OpesMessageDto) {
//                var payment = amqpMessageDto.getContent();
//                var res = invoiceService.requestExport(true, payment.getPolNo(), payment.getGoodCode(), payment.getProgCode(), payment.getInvoice());
//                if (!res.isSuccess()) {
//                    logExportingError(payment.getPolNo(), payment.getGoodCode(), payment.getProgCode(), payment.getInvoice(), res.getMessage());
//                }
//            }
//        } catch (Exception e) {
//            log.error(e.getMessage(), e);
//            try {
//                OpesMessageDto<PayExportInvoiceDto> amqpMessageDto = objectMapper.readValue(message.getBody(), typeRef);
//                var payment = amqpMessageDto.getContent();
//                logExportingError(payment.getPolNo(), payment.getGoodCode(), payment.getProgCode(), payment.getInvoice(), e.getMessage());
//            } catch (IOException ex) {
//            }
//
//            monitoringServices.sendAlert("RabbitListener>invoiceAutoExport error", e.getMessage(), List.of(message, e));
//        }
//    }
//
//    @SneakyThrows
//    private void logExportingError(String polNo, String goodCode, String progCode, PaymentBuyerDto paymentInvoice, String reason) {
//        log.info("logExportingError(): polNo {}, goodCode {}, progCode {}, paymentInvoice {}, and reason {}", polNo, goodCode, progCode, paymentInvoice, reason);
//        var reqError = invoiceRequestErrorRepo.findByGoodCodeOrPolNo(StringUtils.hasText(polNo) ? polNo : goodCode).orElse(new InvoiceRequestError());
//        reqError.setInvoiceGoodCode(goodCode);
//        reqError.setPolNo(polNo);
//        reqError.setLastUpdate(Instant.now());
//        reqError.setProgCode(progCode);
//        reqError.setError(reason);
//        reqError.setRequestBody(objectMapper.writeValueAsString(paymentInvoice));
//        invoiceRequestErrorRepo.save(reqError);
//        invoicePoliciesService.markExportInvoiceError(goodCode, polNo, reqError.getError());
//    }
//}
