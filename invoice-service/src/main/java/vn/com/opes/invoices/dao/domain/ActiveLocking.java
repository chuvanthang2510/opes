package vn.com.opes.invoices.dao.domain;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import javax.persistence.*;
import java.time.Instant;

@Getter
@Setter
@Entity
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor
@Table(name = "active_locking")
public class ActiveLocking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false, nullable = false)
    private Long id;

    @Column(name = "lock_start_time")
    private Instant lockStartTime;

    @Column(name = "lock_end_time")
    private Instant lockEndTime;

    @Column(name = "lock_process_name", nullable = false)
    private String lockProcessName;

    @Column(name = "lock_status")
    private String lockStatus;

    public ActiveLocking(String name){
        this.lockProcessName = name;
    }

}
