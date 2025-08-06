package vn.com.opes.invoices.dao.domain;

import lombok.Data;
import lombok.Getter;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import javax.persistence.*;

@Entity
@Table(name = "email_template")
@Data
@DynamicInsert
@DynamicUpdate
public class EmailTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false, nullable = false)
    private Long id;

    @Column(name = "prog_code")
    private String progCode;

    @Column(name = "invoice_type")
    private String type;

    @Column(name = "email_template")
    private String emailTemplate;
}
