package vn.com.opes.invoices.dto;

import lombok.Data;
import vn.com.opes.invoices.validation.annotation.OneFieldMustNotNull;

@OneFieldMustNotNull(
        fields = {"polNo", "goodCode"},
        message = "PolNo or goodCode mus be set"
)
@Data
public class SearchRequestErrorDto {
    public String polNo;
    public String goodCode;
}
