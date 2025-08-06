package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CoInsuranceDto {
    public String insertBy;
    public String coInsuranceCode;
    public String companyName;
    public String companyAddress;
    public String companyTaxCode;
    public String companyRepresentationName;
    public String companyRepresentationRole;
    public String companyShortName;
    public Long coInsuranceRate;
    public Long coInsurancePremium;
    public Long coInsuranceAmount;
    public String lastUpdateBy;
    protected Long polSumId;
    protected Instant lastUpdate;

    protected Instant insertTime;


}
