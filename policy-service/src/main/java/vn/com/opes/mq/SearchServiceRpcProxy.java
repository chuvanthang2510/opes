package vn.com.opes.mq;

import java.util.List;

public interface SearchServiceRpcProxy {
    void addData(DataType type, List<SearchableFieldDto> dtoList);
}
