package vn.casevault.caseflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Ban ghi lich su xu ly. Chi them, khong sua/xoa (BR-09, co trigger o CSDL): khong co setter. */
@Entity
@Table(name = "processing_history")
public class ProcessingHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_file_id", nullable = false, updatable = false)
    private Long caseFileId;

    @Column(name = "performed_by", nullable = false, updatable = false)
    private Long performedBy;

    @Column(name = "performed_at", nullable = false, updatable = false)
    private Instant performedAt;

    @Column(name = "action", nullable = false, updatable = false)
    private String action;

    @Column(name = "content", updatable = false)
    private String content;

    @Column(name = "old_status_id", updatable = false)
    private Long oldStatusId;

    @Column(name = "new_status_id", updatable = false)
    private Long newStatusId;

    protected ProcessingHistory() {
    }

    public ProcessingHistory(Long caseFileId, Long performedBy, Instant performedAt, String action,
                             String content, Long oldStatusId, Long newStatusId) {
        this.caseFileId = caseFileId;
        this.performedBy = performedBy;
        this.performedAt = performedAt;
        this.action = action;
        this.content = content;
        this.oldStatusId = oldStatusId;
        this.newStatusId = newStatusId;
    }

    public Long getId() { return id; }
    public Long getCaseFileId() { return caseFileId; }
    public Long getPerformedBy() { return performedBy; }
    public Instant getPerformedAt() { return performedAt; }
    public String getAction() { return action; }
    public String getContent() { return content; }
    public Long getOldStatusId() { return oldStatusId; }
    public Long getNewStatusId() { return newStatusId; }
}
