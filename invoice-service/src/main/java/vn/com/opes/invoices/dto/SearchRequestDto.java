package vn.com.opes.invoices.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.utils.DateTimeUtil;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SearchRequestDto {
    private String polNo;
    private String goodCode;
    private String buyerEmail;
    private String buyerName;
    private String comName;
    private String taxCode;

    private String fromDate;
    private String toDate;
    private String channel;
    private String invoiceNo;
    private String accessCode;
    private String status;


    public Instant fromDateInstance() {
        return DateTimeUtil.toInstant(fromDate, "dd-MM-yyyy");
    }

    public Instant toDateInstance() {
        //ADD 23h59p59s to toDate
        if (toDate != null) {
            return DateTimeUtil.toInstant(toDate, "dd-MM-yyyy").plusSeconds(86390);
        }
        return null;
    }

    public boolean valid(){
        return StringUtils.hasText(polNo)
                || StringUtils.hasText(goodCode)
                || StringUtils.hasText(buyerEmail)
                || StringUtils.hasText(buyerName)
                || StringUtils.hasText(comName)
                || StringUtils.hasText(taxCode)
                || StringUtils.hasText(fromDate)
                || StringUtils.hasText(toDate)
                || StringUtils.hasText(invoiceNo)
                || StringUtils.hasText(accessCode)
                || StringUtils.hasText(status)
        ;
    }
}
