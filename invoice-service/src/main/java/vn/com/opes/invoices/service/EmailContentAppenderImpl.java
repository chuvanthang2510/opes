package vn.com.opes.invoices.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.alerts.dto.OfficialEmailDto;
import vn.com.opes.integration.storage.StorageClientService;
import vn.com.opes.invoices.cache.CacheEmailTemplate;
import vn.com.opes.invoices.costs.EmailType;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.costs.InvoiceTransactionType;
import vn.com.opes.invoices.dao.domain.*;
import vn.com.opes.invoices.dao.repos.InvoiceRequestAdjustmentRepo;
import vn.com.opes.invoices.dao.repos.InvoiceRequestExportRepo;
import vn.com.opes.invoices.dao.repos.VnptInvProductRepo;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class EmailContentAppenderImpl implements EmailContentAppender {
    @Value("${opes.docUrl.domain}")
    private String opesUrlDomain;
    @Value(("${alert.email.default-prog-code:DEFAULT}"))
    private String defaultProCode;
    @Value("${vatinv.vnptv2.pattern}")
    private String invPattern;
    private String invSerial;
    @Value("${vatinv.vnptv2.website}")
    private String website;

    @Autowired
    private CacheEmailTemplate cacheEmailTemplate;
    @Autowired
    private InvoiceRequestExportRepo invoiceRequestExportRepo;
    @Autowired
    private InvoiceRequestAdjustmentRepo invoiceRequestAdjustmentRepo;
    @Autowired
    private InvoiceSupporterService invoiceSupporterService;
    @Autowired
    private StorageClientService storageClientService;
    @Autowired
    private VnptInvProductRepo vnptInvProductRepo;

    @PostConstruct
    public void init() {
        this.invSerial = invoiceSupporterService.makeInvoiceSerial();
    }


    @Override
    public void appendContent(OfficialEmailDto emailDto, InvoiceRequest request, PaymentBuyer paymentBuyer, InvoiceRequestAdjustment invoiceAdjustment) {
        String polsNos = null;
        if (InvoiceTransactionType.isExport(request.getInvoiceTransaction())) {
            polsNos = invoiceRequestExportRepo.findAllByRequestId(request.getId()).stream().map(InvoiceRequestExport::getPolNo).collect(Collectors.joining(","));

        } else {
            invoiceAdjustment = invoiceRequestAdjustmentRepo.findOneByAdjustRequestId(request.getId()).orElse(null);
            if (invoiceAdjustment != null) {
                polsNos = invoiceAdjustment.getPolNo();
            }
        }

        var vnptInvProduct = vnptInvProductRepo.findAllByRequestId(request.getId());

        var emailTemplate = cacheEmailTemplate.getTemplate(request.getProgCode(), EmailType.of(invoiceAdjustment));
        emailTemplate = StringUtils.hasText(emailTemplate)
                ? emailTemplate
                : cacheEmailTemplate.getTemplate(defaultProCode, EmailType.of(invoiceAdjustment));

        if (StringUtils.hasText(emailTemplate)) {
            var finalInvoiceAdjustment = invoiceAdjustment;
            emailDto.setTemplateCode(emailTemplate);
            emailDto.setData(new HashMap<>() {{
                put("policy_holder_name", Optional.ofNullable(paymentBuyer).map(PaymentBuyer::getInvoiceBuyerName).orElse(""));
                put("policy_number", Optional.ofNullable(finalInvoiceAdjustment).map(InvoiceRequestAdjustment::getPolNo).orElse(""));
                put("product_name", vnptInvProduct.stream().map(VnptInvProduct::getProdName).collect(Collectors.joining(", ")));
                put("inv_pattern", invPattern);
                put("inv_serial", invSerial);
                put("invoice_no", request.getInvoiceNo());
                put("access_code", request.getAccessCode());
                put("total_fee", vnptInvProduct.stream().mapToLong(VnptInvProduct::getAmount).sum());
                put("invoice_portal", website);

                String exportDate = null;
                if (StringUtils.hasText(request.getInvoiceTransferData())) {
                    Matcher matcher = Pattern.compile("<ArisingDate>(.*?)</ArisingDate>").matcher(request.getInvoiceTransferData());
                    while (matcher.find()) {
                        exportDate = matcher.group(1);
                    }
                }
                put("exported_date", Optional.ofNullable(exportDate).orElse(""));
            }});
        } else {
            setDefaultEmailContent(emailDto,
                    request,
                    invoiceAdjustment,
                    Optional.ofNullable(paymentBuyer).map(PaymentBuyer::getInvoiceBuyerName).orElse(""),
                    polsNos,
                    Optional.ofNullable(invoiceAdjustment).map(InvoiceRequestAdjustment::getAdjustMinutesFile).orElse(null)
            );
        }

        if (InvoiceRequestType.isAttachedDoc(request.getInvReqType())
                && invoiceAdjustment != null
                && isCancelInvoice(invoiceAdjustment.getAdjustInvReqType())) {
            emailDto.setAttachments(opesUrlDomain + "/" + invoiceAdjustment.getAdjustMinutesFile());
        }

        if (StringUtils.hasText(request.getInvoiceFileUrl())) {
            emailDto.setAttachments(
                    Optional.ofNullable(emailDto.getAttachments()).map(v -> v + ";").orElse("") + request.getInvoiceFileUrl()
            );
        }
    }

    private boolean isCancelInvoice(String adjustInvReqType) {
        return StringUtils.hasText(adjustInvReqType)
                && (InvoiceRequestType.CANCEL_INVOICE.getValue().equals(adjustInvReqType)
                || InvoiceRequestType.INV_TER_REFUND.getValue().equals(adjustInvReqType)
        );
    }

    private void setDefaultEmailContent(OfficialEmailDto emailDto,
                                        InvoiceRequest request,
                                        InvoiceRequestAdjustment invoiceAdjustment,
                                        String buyerName,
                                        String polsNos,
                                        String minutesFile) {
        if (StringUtils.hasText(request.getProgCode())
                && request.getProgCode().equals("PROG_SME_CRL")) {
            var mailBody = "<b>Kính gửi Quý khách " + buyerName + "</b> <br/><br/>" +
                    "Công ty Cổ phần Bảo hiểm OPES (“OPES”) xin chân thành cảm ơn Quý khách đã lựa chọn tham gia " +
                    "sản phẩm bảo hiểm BẢO HIỂM SỨC KHỎE NGƯỜI VAY TÍN DỤNG của chúng tôi.<br/>" +
                    "OPES xin thông báo Hóa đơn giá trị gia tăng theo yêu cầu của Quý khách cho hợp đồng bảo hiểm số " + polsNos + " " +
                    "đã được phát hành thành công theo các thông tin chi tiết sau:<br/>" +
                    "Mẫu số: <span style='color:red; font-weight: bold;'> " + invPattern + "</span><br />" +
                    "Ký hiệu: <span style='color:red; font-weight: bold;'> " + invSerial + " </span><br />" +
                    "Số hóa đơn:<span style='color:red; font-weight: bold;'> " + request.getInvoiceNo() + "</span><br />" +
                    "Mã tra cứu:<span style='color:red; font-weight: bold;'> " + request.getAccessCode() + "</span><br />" +
                    "Quý khách vui lòng truy cập địa chỉ <a href='" + website + "'>website portal</a> để tra cứu hóa đơn<br />" +
                    "Mọi thắc mắc và góp ý, xin vui lòng liên hệ với đường dây nóng của công ty theo số <b>1800 55 88 55</b> <i>(miễn phí)</i> hoặc gửi email tới hòm thư: <i>dichvukhachhang@opes.com.vn</i> Chúng tôi luôn sẵn sàng phục vụ Quý khách." +
                    "<br/>Trân trọng kính chào!" +
                    "<br/><br/><span style='color:red; font-weight: bold;'>Lưu ý:</span> <strong>Ðây là thư thông báo được gửi tự động từ hệ thống, Quý khách vui lòng không trả lời vào hộp thư này.</strong><br /><br />";
            emailDto.setContent(mailBody);
        } else {
            var mailBody = "<b>Kính gửi Quý khách hàng!</b> <br/><br/>Xin trân trọng cảm ơn Quý khách hàng đã tin dùng sản phẩm bảo hiểm của Công ty cổ phần bảo hiểm OPES." +
                    "<br/>Chúng tôi xin thông báo OPES đã thực hiện phát hành hóa đơn điện tử cho quý khách." +
                    "<br/><br/><b>Thông tin chi tiết hóa đơn phát hành</b><br/>" +
                    "Số hợp đồng bảo hiểm: <span style='color:red; font-weight: bold;'>" + polsNos + "</span><br />" +
                    "Mẫu số: <span style='color:red; font-weight: bold;'>" + invPattern + "</span><br />" +
                    "Ký hiệu: <span style='color:red; font-weight: bold;'> " + invSerial + " </span><br />" +
                    "Số hóa đơn:<span style='color:red; font-weight: bold;'>" + request.getInvoiceNo() + "</span><br />" +
                    "Mã tra cứu:<span style='color:red; font-weight: bold;'>" + request.getAccessCode() + "</span><br />" +
                    "Quý khách vui lòng truy cập địa chỉ <a href='" + website + "'>website portal</a> để tra cứu hóa đơn của mình<br />";

            if (invoiceAdjustment != null && InvoiceRequestType.isCancelInvoice(invoiceAdjustment.getAdjustInvReqType())) {
                mailBody = mailBody
                        + "<br/><br/>Quý khách vui lòng làm theo hướng dẫn bên dưới để hoàn thiện chứng từ kế toán theo quy định.<br/>"
                        + "Vui lòng ký và đóng dấu lên Biên bản (ưu tiên ký số) và gửi lại theo địa chỉ sau:<br/>"
                        + "1. Biên bản ký số/bản scan: Vui lòng gửi về địa chỉ email quanlyhopdong@opes.com.vn;<br/>"
                        + "2. Biên bản ký đóng dấu đỏ: Vui lòng gửi về địa chỉ sau<br/>"
                        + "<b>Ban quản lý Hợp đồng (Công ty Cổ phần Bảo hiểm OPES)</b><br/>"
                        + "<b>Địa chỉ: Tầng 6, tòa nhà số 5 Điện Biên Phủ, P. Điện Biên, Q. Ba Đình, TP. Hà Nội</b>";
                mailBody = mailBody
                        + "Biên bản sửa đổi: <br/>" + storageClientService.getUrl(minutesFile) + "<br/> <br />";
            }

            String footer = "<br/><span style='color:red; font-weight: bold;'>Chú ý:</span> <strong>Đây là mail tự động từ hệ thống. Quý khách vui lòng không trả lời mail.</strong><br /><br />" +
                    "Trân trọng cảm ơn.";

            mailBody = mailBody + footer;
            emailDto.setContent(mailBody);
        }
        emailDto.setSubject("OPES - Thông báo phát hành hóa đơn điện tử");
    }
}
