package vn.com.opes.invoices.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;


@Setter
@Getter
public class InvoiceCoreExportDto {
    private String consolidatedInstallmentId;
    private BuyerInfo contactInfo;
    private List<Installment> installments;
    private String progCode = "PROG_CODE_CORE" ;


    @Setter
    @Getter
    public static class BuyerInfo{
        private Boolean isLegalEntity;
        private String buyerName;
        private String companyName;
        private String companyTaxCode;
        private String address;
        private String email;
        private String phone;
    }

    @Setter
    @Getter
    public static class Installment{
        private Long installmentId;
        private Double chargeAmount;
        private Double receivedAmount;
        private Instant expireDate;
        private Instant receivedDate;
        private PolicyDetail associatedPolicy;
    }

    @Setter
    @Getter
    public static class PolicyDetail{
        private String polProgCode;
        private String polChannel;
        private String polNo;
        private Instant polEffectiveDate;
        private Instant polExpireDate;
        private List<Coverage> coverages;
        private List<CoreCoinSurerObject> coreCoinSurerObjects;
        private DiscountObject discountObject;
    }


    @Setter
    @Getter
    public static class Coverage{
        private String covCode;
        private String covName;
        private String exportInvoiceName;
        private Double invoiceVatRate;
        private Boolean canAdjustPremium;
        private Double covAmount;
        private Double covNetPremium;
        private Double covGrossPremium;

        private Double installmentCovNetPremium;
        private Double installmentCovGrossPremium;

    }

    @Setter
    @Getter
    public static class CoreCoinSurerObject {
        public String companyName;
        public String companyAddress;
        public String companyTaxCode;
        public Long coInsuranceRate;
    }

    @Setter
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DiscountObject{
        private String discountCode;
        private Double disCountInvoiceVatRate;
        private Double disCountNetPremium;
        private Double disCountGrossPremium;
    }
}
