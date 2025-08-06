package vn.com.opes.invoices.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.integration.alerts.AlertClientServices;
import vn.com.opes.integration.alerts.dto.OfficialEmailDto;
import vn.com.opes.integration.restclient.service.HttpClientService;
import vn.com.opes.integration.storage.StorageClientService;
import vn.com.opes.invoices.cache.CacheEmailTemplate;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.costs.EmailType;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.costs.InvoiceTransactionType;
import vn.com.opes.invoices.dao.domain.InvoiceRequest;
import vn.com.opes.invoices.dao.domain.InvoiceRequestAdjustment;
import vn.com.opes.invoices.dao.domain.InvoiceRequestExport;
import vn.com.opes.invoices.dao.domain.PaymentBuyer;
import vn.com.opes.invoices.dao.repos.*;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;
import vn.com.opes.invoices.flow.steps.InvoiceTaskEmailSender;
import vn.com.opes.invoices.kafka.KafkaInternalInvoiceTask;
import vn.com.opes.microbase.OpesMicroMonitor;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;
import vn.com.opes.microbase.payload.OpesResponseString;

import javax.annotation.PostConstruct;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InvoiceTask04EmailSender implements InvoiceTaskEmailSender {

    @Value("${teams.invoice.info-webhook-url}")
    private String infoInvoiceTeamWebhookUrl;

    @Value("${teams.invoice.info-no-email-url}")
    private String infoInvoiceTeamNoEmailUrl;

    @Value("${teams.invoice.error-webhook-url}")
    private String errorInvoiceTeamWebhookUrl;

    @Value(("${alert.sending-second-invoice.enabled}"))
    private boolean sendingSecondInvoiceEnabled;
    @Value(("${alert.email.default-prog-code:DEFAULT}"))
    private String defaultProCode;

    @Value(("${email.default-to}"))
    private String defaultEmailTo;
    @Value("${email.cc}")
    private String defaultEmailCc;


    @Autowired
    private OpesMicroMonitor opesMicroMonitor;

    @Autowired
    private VnptInvInvoiceRepo invoiceRepo;

    @Autowired
    private VnptInvProductRepo productRepo;

    @Autowired
    private VnptInvRepo vnptInvRepo;

    @Autowired
    private InvoiceRequestRepo invoiceRequestRepo;

    @Autowired
    private PaymentBuyerRepo paymentBuyerRepo;

    @Autowired
    private PaymentDetailRepo paymentDetailRepo;

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private AlertClientServices alertClientServices;

    @Autowired
    private CacheInvoices cacheInvoices;

    @Autowired
    private InvoicePoliciesService invoicePoliciesService;

    @Value("${vatinv.vnptv2.pattern}")
    private String invPattern;

    @Value("${vatinv.vnptv2.website}")
    private String website;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${opes.docUrl.domain}")
    private String opesUrlDomain;

    @Autowired
    private HttpClientService httpClientService;
    @Autowired
    private InvoiceRequestAdjustmentRepo invoiceRequestAdjustmentRepo;
    @Autowired
    private EmailContentAppender emailContentAppender;


    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class WebhookTeamDto {
        private String type;
        private String text;
        private List<Attachment> attachments;

        @Data
        public static class Attachment {
            private String contentType;
            private Object contentUrl;
            private Content content;
        }

        @Data
        public static class Body {
            private String type;
            private String text;
            private boolean wrap = true;
            private List<Item> items;
        }

        @Data
        public static class Item {
            private String type;
            private String text;
            private String size;
            private String weight;
            private boolean wrap = true;
        }

        @Data
        public static class Content {
            @JsonProperty("$schema")
            private String schema;
            private String type;
            private String version;
            private List<Body> body;
            private Msteams msteams;
        }

        @Data
        public static class Entity {
            private String type;
            private String text;
            private Mentioned mentioned;
        }

        @Data
        public static class Mentioned {
            private String id;
            private String name;
        }

        @Data
        public static class Msteams {
            private String width;
            private String height;
            private List<Entity> entities;
        }
    }


    public OpesResponseString sendHookInfoInvoiceTeamsChannel(String subject, String content) {
        try {
            String stringBuilder = "To: KT team" + "</br>" +
                    "<b>" + subject + "</b></br>" +
                    content + opesMicroMonitor.shortInstanceInfo();

            var result = httpClientService.callPostJson(infoInvoiceTeamWebhookUrl, WebhookTeamDto.builder()
                    .text(stringBuilder)
                    .build(), new ParameterizedTypeReference<String>() {
            });


            if (!result.getStatusCode().is2xxSuccessful()) {
                return OpesResponseString.of(OpesStatusCode.BIND_ERROR, result.getBody());
            }

            return OpesResponseString.of(result.getBody());
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
            return OpesResponseString.of(OpesStatusCode.HTTP_CONNECTION_FAIL, ex.getMessage());
        }

    }

    public OpesResponseString sendHookErrorInvoiceTeamsChannel(String subject, String content) {

        try {
            String stringBuilder = "<b>" + subject + "</b></br>" +
                    content + opesMicroMonitor.shortInstanceInfo();

            var result = httpClientService.callPostJson(errorInvoiceTeamWebhookUrl, WebhookTeamDto.builder()
                    .text(stringBuilder)
                    .build(), new ParameterizedTypeReference<String>() {
            });


            if (!result.getStatusCode().is2xxSuccessful()) {
                return OpesResponseString.of(OpesStatusCode.BIND_ERROR, result.getBody());
            }

            return OpesResponseString.of(result.getBody());
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
            return OpesResponseString.of(OpesStatusCode.HTTP_CONNECTION_FAIL, ex.getMessage());
        }

    }

    private OpesResponseString sendHookNoEmailInvoiceTeamsChannel(OfficialEmailDto emailDto) {
        try {
            String stringBuilder = "<span style='color:red; font-weight: bold;'>Không có địa chỉ mail người nhận hoá đơn</span></br>" +
                    "<b>" + emailDto.getSubject() + "</b></br>" +
                    emailDto.getContent() + opesMicroMonitor.shortInstanceInfo();

            var result = httpClientService.callPostJson(
                    infoInvoiceTeamNoEmailUrl,
                    WebhookTeamDto.builder()
                            .text(stringBuilder)
                            .build(),
                    new ParameterizedTypeReference<String>() {
                    });


            if (!result.getStatusCode().is2xxSuccessful()) {
                return OpesResponseString.of(OpesStatusCode.BIND_ERROR, result.getBody());
            }

            return OpesResponseString.of(result.getBody());
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
            return OpesResponseString.of(OpesStatusCode.HTTP_CONNECTION_FAIL, ex.getMessage());
        }

    }

    public OpesResponseDto<Boolean> sendErrorEmailInvoice(InvoiceRequest request) {
        OpesResponseDto<Boolean> response = OpesResponseDto.of(true);
        String sb = "Hoá đơn phát hành cho Mã tra cứu: " + request.getAccessCode() + "<br/>" +
                "- Mã đơn hàng: " + request.getInvoiceGoodCode() + "<br/>" +
//                "- Số hợp đồng: " + request.getPolNo() + "<br/>" +
                "- Số yêu cầu: " + request.getId() + "<br/>" +
                "- Số hoá đơn: " + request.getInvoiceNo() + "<br/>" +
                "- Kênh xuất hoá đơn: " + request.getExporter() + "<br/></br>" +
                "- <span style='color:red; font-weight: bold;'>LỖI từ cơ quan THUÊ:</span> " + request.getExporterMessage() + "<br/>" +
                "-------------------------------<br/><br/>" +
//                .append("Email tự động gửi từ hệ thống<br/>Vui lòng KHÔNG reply")
                "<br/>" + "<br/>" + "<br/>";
        sendHookErrorInvoiceTeamsChannel(
                "[invoice] LỖIII hoá đơn từ Cơ quan THUẾ!!"
                , sb);

        return response;
    }


    public OpesResponseDto<Boolean> sendMailInvoiceToCustomer(KafkaInternalInvoiceTask task) {
        return sendMailInvoiceToCustomer(task.getRequestId(), false);
    }

    @Override
    public OpesResponseDto<Boolean> sendMailInvoiceToCustomer(Long requestId, boolean force) {
        OpesResponseDto<Boolean> response = new OpesResponseDto<>();
        try {

            invoiceRequestRepo.findById(requestId).ifPresent(request -> {
                response.setContent(true);
                if (force
                        || request.getStatus().equals(InvoiceRequestStatus.EXPORT_GOV_DONE)
                        || request.getStatus().equals(InvoiceRequestStatus.EMAIL_PROCESSING)
                ) {
                    InvoiceRequestAdjustment invoiceAdjustment = null;
                    var paymentBuyer = paymentBuyerRepo.findOneByRequestId(requestId);

                    OfficialEmailDto emailDto = new OfficialEmailDto();
                    emailDto.setSource("invoice-service");
                    emailDto.setRefBusinessId(requestId + "");
                    emailDto.setExchangeName("system-admin");

                    emailContentAppender.appendContent(emailDto, request, paymentBuyer, invoiceAdjustment);

                    if ((paymentBuyer != null && StringUtils.hasText(paymentBuyer.getInvoiceEmail()))) {
                        emailDto.setTo(paymentBuyer.getInvoiceEmail());
                        emailDto.setCc(defaultEmailCc);
                        var res = alertClientServices.sendOfficialEmail(emailDto);
                        log.info("Response of the sending-email api {}", res);
                        if (res != null) {
                            request.setExporterMessage("Email Message: " + (res.isSuccess() ? res.getContent() : res.getMessage()));
                        }
                    } else {
                        sendHookNoEmailInvoiceTeamsChannel(emailDto);
                    }

                    request.setStatus(InvoiceRequestStatus.EMAIL_DONE);
                    request.setLastUpdate(Instant.now());
                    invoiceRequestRepo.saveAndFlush(request);
                }
            });
        } catch (Exception ex) {
            log.error("sendMailInvoiceToCustomer: requestId = " + requestId, ex);
            monitoringServices.sendError("Can not send email", List.of("requestId: " + requestId), ex);
            response.setContent(false);
            response.setResponseConde(OpesStatusCode.SERVER_ERROR);
            response.appendMessage(ex.getMessage());
        }
        return response;
    }

    private boolean checkSendingSecondInvoiceCondition(InvoiceRequest request, InvoiceRequestAdjustment invoiceAdjustment) {
        if (sendingSecondInvoiceEnabled || invoiceAdjustment == null) return true;

        var existed = invoiceRequestAdjustmentRepo.findAllByExportRequestIdAndAdjustSuccessful(invoiceAdjustment.getExportRequestId(), true)
                .stream()
                .anyMatch(ia -> InvoiceRequestType.isChangedFeeInvoice(ia.getAdjustInvReqType()) && ia.getInsertTime().isBefore(invoiceAdjustment.getInsertTime()));

        return !existed;
    }
}
