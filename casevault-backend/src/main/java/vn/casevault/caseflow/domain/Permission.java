package vn.casevault.caseflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "permissions")
public class Permission {

    @Id
    private Long id;

    @Column(name = "code", nullable = false)
    private String code;

    protected Permission() {
    }

    public Permission(Long id, String code) {
        this.id = id;
        this.code = code;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
}
