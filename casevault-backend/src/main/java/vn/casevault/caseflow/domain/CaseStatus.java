package vn.casevault.caseflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "case_statuses")
public class CaseStatus {

    @Id
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "is_closed", nullable = false)
    private boolean closed;

    protected CaseStatus() {
    }

    public CaseStatus(Long id, String name, int sortOrder, boolean closed) {
        this.id = id;
        this.name = name;
        this.sortOrder = sortOrder;
        this.closed = closed;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
    public boolean isClosed() { return closed; }
}
