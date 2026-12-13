package vn.casevault.caseflow.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Mot dong cua bang chuyen trang thai hop le (BR-02). */
@Entity
@Table(name = "status_transitions")
public class StatusTransition {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "from_status_id")
    private CaseStatus fromStatus;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "to_status_id")
    private CaseStatus toStatus;

    /** Quyen can co (cot "Ai thuc hien"); null = khong doi quyen. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "required_permission_id")
    private Permission requiredPermission;

    protected StatusTransition() {
    }

    public StatusTransition(Long id, CaseStatus fromStatus, CaseStatus toStatus, Permission requiredPermission) {
        this.id = id;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.requiredPermission = requiredPermission;
    }

    public Long getId() { return id; }
    public CaseStatus getFromStatus() { return fromStatus; }
    public CaseStatus getToStatus() { return toStatus; }
    public Permission getRequiredPermission() { return requiredPermission; }
}
