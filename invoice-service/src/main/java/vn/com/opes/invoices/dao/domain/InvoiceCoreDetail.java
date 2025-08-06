package vn.com.opes.invoices.dao.domain;

import com.vladmihalcea.hibernate.type.json.JsonBinaryType;
import lombok.Data;
import org.hibernate.annotations.*;

import javax.persistence.*;
import javax.persistence.Entity;
import javax.persistence.Table;

@Data
@Entity
@Table(name = "invoice_core_detail")
@TypeDef(name = "jsonb", typeClass = JsonBinaryType.class)
public class InvoiceCoreDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false, nullable = false)
    protected Long id;

    @Column(name = "request_id")
    private Long requestId;

    @Type(type = "jsonb")
    @Column(name = "data", columnDefinition = "jsonb")
    private Object data;

    @Column(name = "status_call_back")
    private String statusCallBack;

    @Column(name = "message")
    private String message;

}
