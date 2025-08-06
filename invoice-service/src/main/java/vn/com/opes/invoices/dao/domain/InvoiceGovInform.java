package vn.com.opes.invoices.dao.domain;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;

import javax.persistence.*;
import java.time.Instant;

@Getter
@Entity
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor
@Table(name = "invoice_gov_informs")
public class InvoiceGovInform {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false, nullable = false)
    protected Long id;

    @Column(name = "request_id")
    protected Long requestId;

    @Column(name = "insert_time")
    private Instant insertTime;

    @Column(name = "insert_by")
    private String insertBy;

    @Setter
    @Column(name = "last_update")
    private Instant lastUpdate;

    @Setter
    @Column(name = "last_update_by")
    private String lastUpdateBy;

    @Column(name = "invoice_good_code")
    private String invoiceGoodCode;

    @Column(name = "prog_code")
    private String progCode;

    @Setter
    @Column(name = "status")
    private String status;

    @Column(name = "exporter")
    private String exporter;

    @Column(name = "access_code")
    private String accessCode;


    @Setter
    @Column(name = "invoice_no")
    private String invoiceNo;


    @Setter
    @Column(name = "gov_inform_result")
    private String govInformResult;


    @Setter
    @Column(name = "exporter_message")
    private String exporterMessage;

    @Column(name = "gov_invoice_code")
    private String govInvoiceCode;

    @Setter
    @Column(name = "execution_counter")
    private Long executionCounter;

    @Setter
    @Column(name = "invoice_export_date")
    private Instant invoiceExportDate;


    @Column(name = "invoice_serial")
    private String invoiceSerial;

    @Column(name = "is_idit")
    private Boolean isIdit;

    @Column(name = "inv_req_type")
    private String invReqType;

    @Column(name = "adjusted_inv_key")
    private String adjustedInvKey;

    @Setter
    @Column(name = "invoice_hash_key")
    private String invoiceHashKey;

    @Setter
    @Column(name = "invoice_transaction")
    private String invoiceTransaction;

    @Setter
    @Column(name = "execution_type")
    private String executionType;

    @Setter
    @Column(name = "invoice_transfer_data")
    private String invoiceTransferData;

    @Column(name = "invoice_tax_code")
    private String invoiceTaxCode;

    @Setter
    @Column(name = "reason")
    private String reason;

    public InvoiceGovInform(InvoiceRequest other){
        this.requestId = other.getId();
        this.insertTime = Instant.now();
        this.insertBy = other.getInsertBy();
        this.lastUpdate = Instant.now();
        this.lastUpdateBy = other.getLastUpdateBy();
        this.invoiceGoodCode = other.getInvoiceGoodCode();
        this.progCode = other.getProgCode();
        this.status = InvoiceRequestStatus.PENDING;
        this.exporter = other.getExporter();
        this.accessCode = other.getAccessCode();
        this.invoiceNo = other.getInvoiceNo();
        this.exporterMessage = other.getExporterMessage();
        this.govInvoiceCode = other.getGovInvoiceCode();
        this.executionCounter = other.getExecutionCounter();
        this.invoiceExportDate = other.getInvoiceExportDate();
        this.invoiceSerial = other.getInvoiceSerial();
        this.isIdit = other.getIsIdit();
        this.invReqType = other.getInvReqType();
//        this.adjustedInvKey = other.getAdjustedInvKey();
//        this.invoiceHashKey = other.getInvoiceHashKey();
//        this.invoiceTransaction = other.getInvoiceTransaction();
//        this.executionType = other.getExecutionType();
//        this.invoiceTransferData = other.getInvoiceTransferData();
        this.invoiceTaxCode = other.getInvoiceTaxCode();
    }
}
