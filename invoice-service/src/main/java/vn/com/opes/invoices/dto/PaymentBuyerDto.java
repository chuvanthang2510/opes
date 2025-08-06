package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.policies.dto.kafka.KafkaPolicyInvoiceDto;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.dao.domain.InvoiceRequest;
import vn.com.opes.invoices.dao.domain.PaymentBuyer;

import javax.persistence.Column;
import java.io.Serializable;
import java.time.Instant;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class PaymentBuyerDto implements Serializable {
//    private Long id;
//    private Instant insertTime;
//    private String insertBy;
    private Instant lastUpdate;
    private String lastUpdateBy;
    private Boolean isDelete;
    private Long invoiceFee;
    @JsonIgnore
    private Long requestId;
    private Long invoiceFeeVat;
    private String invoiceGoodCode;
    private String invoiceCompanyName;
    private String invoiceTaxCode;
    private String invoiceBuyerName;
    private String invoiceAddress;
    private String invoiceEmail;
    private String invoicePhone;
    private Boolean invoiceIsCompany;
//    private Boolean invoiceExport;
//    private String invoiceStatus;
    private String invoiceFileUrl;

    private String executionType;
    private String invReqType;
    private String polNo;
    private Long policyChangedId;
    private String terminateReason;

    public PaymentBuyerDto(PaymentBuyer other) {
//        this.id = other.getId();
//        this.insertTime = other.getInsertTime();
//        this.insertBy = other.getInsertBy();
        this.requestId = other.getRequestId();
        this.lastUpdate = other.getLastUpdate();
        this.lastUpdateBy = other.getLastUpdateBy();
//        this.isDelete = other.getIsDelete();
        this.invoiceFee = other.getInvoiceFee();
        this.invoiceFeeVat = other.getInvoiceFeeVat();
        this.invoiceGoodCode = other.getInvoiceGoodCode();
        this.invoiceCompanyName = other.getInvoiceCompanyName();
        this.invoiceTaxCode = other.getInvoiceTaxCode();
        this.invoiceBuyerName = other.getInvoiceBuyerName();
        this.invoiceAddress = other.getInvoiceAddress();
        this.invoiceEmail = other.getInvoiceEmail();
        this.invoicePhone = other.getInvoicePhone();
        this.invoiceIsCompany = other.getInvoiceIsCompany();
//        this.invoiceExport = other.getInvoiceExport();
//        this.invoiceStatus = other.getInvoiceStatus();
        this.invoiceFileUrl = other.getInvoiceFileUrl();
    }

    public PaymentBuyerDto(KafkaPolicyInvoiceDto.InvoiceRequestDto other) {
//        this.id = other.getId();
//        this.insertTime = other.getInsertTime();
//        this.insertBy = other.getInsertBy();
        this.requestId = other.getRequestId();
        this.lastUpdate = other.getLastUpdate();
        this.lastUpdateBy = other.getLastUpdateBy();
//        this.isDelete = other.getIsDelete();
        this.invoiceFee = other.getInvoiceFee();
        this.invoiceFeeVat = other.getInvoiceFeeVat();
        this.invoiceGoodCode = other.getInvoiceGoodCode();
        this.invoiceCompanyName = other.getInvoiceCompanyName();
        this.invoiceTaxCode = other.getInvoiceTaxCode();
        this.invoiceBuyerName = other.getInvoiceBuyerName();
        this.invoiceAddress = other.getInvoiceAddress();
        this.invoiceEmail = other.getInvoiceEmail();
        this.invoicePhone = other.getInvoicePhone();
        this.invoiceIsCompany = other.getInvoiceIsCompany();
//        this.invoiceExport = other.getInvoiceExport();
//        this.invoiceStatus = other.getInvoiceStatus();
        this.invoiceFileUrl = other.getInvoiceFileUrl();

        this.executionType = other.getExecutionType();
        if (!StringUtils.hasText(this.executionType)){
            this.executionType = KafkaPolicyInvoiceDto.ExecutionTypeRealtime;
        }
        this.invReqType = other.getInvReqType();

        if (!StringUtils.hasText(this.invReqType)){
            this.invReqType = InvoiceRequestType.INV_ORG.getValue();
        }

//        this.adjustedInvKey = other.getAdjustedInvKey();
        this.policyChangedId = other.getPolicyChangedId();
        this.terminateReason = other.getTerminateReason();
    }
}
