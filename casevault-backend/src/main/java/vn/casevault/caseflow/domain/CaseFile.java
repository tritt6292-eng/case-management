package vn.casevault.caseflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Vu viec. Khong xoa cung (FR-CASE-14, BR-06): chi xoa mem qua deletedAt.
 * Ma vu viec khong doi sau khi cap (BR-01): khong co setter cho caseCode.
 */
@Entity
@Table(name = "case_files")
public class CaseFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_code", nullable = false, updatable = false)
    private String caseCode;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "case_type_id", nullable = false)
    private Long caseTypeId;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    @Column(name = "priority", nullable = false)
    private String priority;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "status_id")
    private CaseStatus status;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "created_by", nullable = false, updatable = false)
    private Long createdBy;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected CaseFile() {
    }

    public CaseFile(Long id, String caseCode, CaseStatus status, Long assigneeId, Long createdBy) {
        this.id = id;
        this.caseCode = caseCode;
        this.status = status;
        this.assigneeId = assigneeId;
        this.createdBy = createdBy;
    }

    /** Ho so do nguoi dung tao hoac duoc giao (ky hieu ◐ cua ma tran phan quyen). */
    public boolean isOwnedBy(Long userId) {
        return userId != null && (userId.equals(createdBy) || userId.equals(assigneeId));
    }

    /** Ho so o trang thai dong (is_closed) thi chi doc (BR-05). */
    public boolean isClosed() {
        return status != null && status.isClosed();
    }

    public Long getId() { return id; }
    public String getCaseCode() { return caseCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Long getCaseTypeId() { return caseTypeId; }
    public void setCaseTypeId(Long caseTypeId) { this.caseTypeId = caseTypeId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public CaseStatus getStatus() { return status; }
    public void setStatus(CaseStatus status) { this.status = status; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public Long getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }
}
