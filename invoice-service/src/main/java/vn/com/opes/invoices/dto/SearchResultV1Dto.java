package vn.com.opes.invoices.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class SearchResultV1Dto {
    private List<ViewRequestPaymentBuyerDto> data;
    private Long totalCount;
    private int pageIdx;
    private int pageSize;
}
