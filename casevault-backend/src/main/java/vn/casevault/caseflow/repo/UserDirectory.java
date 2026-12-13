package vn.casevault.caseflow.repo;

import java.util.Optional;

/** Tra cuu toi thieu ve nguoi dung; SCRUM-405 se mo rong. */
public interface UserDirectory {

    /** true neu ton tai nguoi dung co trang thai ACTIVE. */
    boolean existsActive(Long userId);

    /** Frontend ghi nguoi phu trach bang ho ten: tim nguoi dung ACTIVE theo ho ten (khong phan biet hoa thuong). */
    Optional<Long> findActiveIdByFullName(String fullName);

    /** Ho ten de ghi vao lich su xu ly. */
    Optional<String> findFullName(Long userId);
}
