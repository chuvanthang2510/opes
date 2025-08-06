package vn.com.opes.invoices.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import vn.com.opes.invoices.dao.domain.ViewRequestPaymentBuyer;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class ViewRequestPaymentBuyerDto {

    protected Long id;

    private Instant insertTime;

    private String insertBy;


    private Instant lastUpdate;


    private String lastUpdateBy;

    private Boolean polIsLegacy;

//    private String polNo;


    private String invoiceGoodCode;

    private String progCode;


    private String status;


    private String exporter;


    private String accessCode;


    private String invoiceNo;

    private String invoiceFileUrl;


    private String exporterMessage;


    private String govInvoiceCode;


    private Long totalBeforeVat;


    private Long totalAfterVat;


    private Instant invoiceExportDate;

    private Long buyerId;

//    private Boolean buyerIsDelete;

    private Long buyerInvoiceFee;

    private Long buyerInvoiceFeeVat;

    private String buyerInvoiceCompanyName;

    private String buyerInvoiceTaxCode;

    private String invoiceBuyerName;

    private String invoiceAddress;

    private String invoiceEmail;

    private String invoicePhone;

    private Boolean invoiceIsCompany;

    private Boolean invoiceExport;

    private String invoiceStatus;

    private String buyerInvoiceFileUrl;
    private String channel;

    private List<PaymentDetailDto> paymentDetails;

    public ViewRequestPaymentBuyerDto(ViewRequestPaymentBuyer data) {
        this.id = data.getId();
        this.insertTime = data.getInsertTime();
        this.insertBy = data.getInsertBy();

        this.lastUpdate = data.getLastUpdate();
        this.lastUpdateBy = data.getLastUpdateBy();
        this.polIsLegacy = data.getPolIsLegacy();

//        this.polNo = data.getPolNo();
        this.invoiceGoodCode = data.getInvoiceGoodCode();
        this.status = data.getStatus();
        this.exporter = data.getExporter();
        this.accessCode = data.getAccessCode();
        this.invoiceNo = data.getInvoiceNo();
        this.invoiceFileUrl = data.getInvoiceFileUrl();
        this.exporterMessage = data.getExporterMessage();
        this.govInvoiceCode = data.getGovInvoiceCode();

        this.totalBeforeVat = data.getTotalBeforeVat();
        this.totalAfterVat = data.getTotalAfterVat();
        this.invoiceExportDate = data.getInvoiceExportDate();
        this.buyerId = data.getBuyerId();
//        this.buyerIsDelete = data.getBuyerIsDelete();
        this.buyerInvoiceFee = data.getBuyerInvoiceFee();
        this.buyerInvoiceFeeVat = data.getBuyerInvoiceFeeVat();
        this.buyerInvoiceCompanyName = data.getBuyerInvoiceCompanyName();
        this.buyerInvoiceTaxCode = data.getBuyerInvoiceTaxCode();
        this.invoiceBuyerName = data.getInvoiceBuyerName();
        this.invoiceAddress = data.getInvoiceAddress();
        this.invoiceEmail = data.getInvoiceEmail();
        this.invoicePhone = data.getInvoicePhone();
        this.invoiceIsCompany = data.getInvoiceIsCompany();
//        this.invoiceExport = data.getInvoiceExport();
//        this.invoiceStatus = data.getInvoiceStatus();
        this.buyerInvoiceFileUrl = data.getBuyerInvoiceFileUrl();
        this.channel = data.getChannel();
        this.paymentDetails = data.getPaymentDetails().stream().map(PaymentDetailDto::new).collect(Collectors.toList());
    }
}
