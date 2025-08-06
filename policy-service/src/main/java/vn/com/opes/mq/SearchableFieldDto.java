package vn.com.opes.mq;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
public class SearchableFieldDto implements Serializable {
    private List<Object> values;
    private List<String> tags;

    private String key;
    private Long polSumId;
    private String progCode;
    private String progLine;
}
