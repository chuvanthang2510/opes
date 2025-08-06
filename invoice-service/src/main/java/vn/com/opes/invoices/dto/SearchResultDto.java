package vn.com.opes.invoices.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SearchResultDto <T>{
    private T data;
    private Long totalCount;
    private int pageIdx;
    private int pageSize;

}
