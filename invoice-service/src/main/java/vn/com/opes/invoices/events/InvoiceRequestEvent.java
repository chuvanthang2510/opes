package vn.com.opes.invoices.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.io.Serializable;
import java.time.Instant;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceRequestEvent implements Serializable {
    private Long requestId;
    private String goodCode;
    private String event;
    private Instant eventDate;

    @AllArgsConstructor
    public enum Event {
        REJECT("REJECT"),
        ERROR("ERROR"),
        FINISH("FINISH");

        @Getter
        private String value;
    }
}
