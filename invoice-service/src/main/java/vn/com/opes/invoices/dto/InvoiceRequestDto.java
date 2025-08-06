package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.com.opes.invoices.dao.domain.InvoiceRequest;
import vn.com.opes.invoices.dao.domain.InvoiceRequestExport;

import java.time.Instant;
import java.util.List;


@Getter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceRequestDto {
    private Long id;
    private Instant insertTime;
    private final String version = "2.0";
    private String insertBy;
    private Instant lastUpdate;
    private Instant exportDate;
    private String lastUpdateBy;
    private String invoiceGoodCode;
    @Setter
    private String polNo;
    private String progCode;
    private String status;
    private String accessCode;
    private String invoiceNo;
    @Setter
    private String invoiceSerial;
    private String invoiceFileUrl;
    private String exporterMessage;
    private Long totalBeforeVat;
    private Long totalAfterVat;
    private boolean isCancelled = false;
    @Setter
    private PaymentBuyerDto paymentBuyer;
    @Setter
    private List<InvoiceRequestDto> adjustments;
    private String invReqType;
    private String invoiceTransaction;
    private String executionType;
    private String taxCode;
    @Setter
    private String adjustMinutesFile;
    private String ex1;
    private String ex2;
    private String ex3;
    private String ex4;
    private String ex5;

    public InvoiceRequestDto(InvoiceRequest other, InvoiceRequestExport export, boolean bindAll) {
        this(other,bindAll);
        if (export.getIsCancelled() != null){
            this.isCancelled = export.getIsCancelled();
        }
    }
    public InvoiceRequestDto(InvoiceRequest other, boolean bindAll) {
        this.id = other.getId();
        this.insertTime = other.getInsertTime();
        this.insertBy = other.getInsertBy();
        this.lastUpdate = other.getLastUpdate();
        this.lastUpdateBy = other.getLastUpdateBy();
//        this.polIsLegacy = other.getPolIsLegacy();
//        this.polNo = other.getPolNo();
        this.invoiceGoodCode = other.getInvoiceGoodCode();
        this.progCode = other.getProgCode();
        this.status = other.getStatus();
        this.totalAfterVat = other.getTotalAfterVat();
        this.totalBeforeVat = other.getTotalBeforeVat();
        this.invoiceNo = other.getInvoiceNo();
        this.exportDate = other.getInvoiceExportDate();
        this.invoiceSerial = other.getInvoiceSerial();
        this.invReqType = other.getInvReqType();
        this.invoiceTransaction = other.getInvoiceTransaction();
        this.executionType = other.getExecutionType();
        this.accessCode = other.getAccessCode();
        this.invoiceFileUrl = other.getInvoiceFileUrl();
        this.exporterMessage = other.getExporterMessage();
        this.taxCode = other.getInvoiceTaxCode();
        this.ex1 = other.getEx1();
        this.ex2 = other.getEx2();
        this.ex3 = other.getEx3();
        this.ex4 = other.getEx4();
        this.ex5 = other.getEx5();
    }
}
