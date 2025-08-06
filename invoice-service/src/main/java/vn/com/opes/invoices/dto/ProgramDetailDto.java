package vn.com.opes.invoices.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import vn.com.opes.invoices.dao.domain.InvoicePolConfig;

import java.io.Serializable;

@Getter
@Setter
@ToString
public class ProgramDetailDto implements Serializable {
    private String progCode;
    private String commName;
    private boolean isLegacy = false;
    private boolean allowExport = false;
    private boolean allowAdjust = false;
    private boolean allowCancel = false;

    public ProgramDetailDto(){}
    public ProgramDetailDto(InvoicePolConfig other){
        this.progCode = other.getProgCode();
        this.commName = other.getProgName();
        this.isLegacy = other.getIsLegacy();
        this.allowExport = other.getAllowExport();
        this.allowAdjust = other.getAllowAdjust();
        this.allowCancel = other.getAllowCancel();
    }

}
