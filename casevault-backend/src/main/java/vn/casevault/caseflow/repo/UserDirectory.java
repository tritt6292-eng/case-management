package vn.casevault.caseflow.repo;

/** Tra cuu toi thieu ve nguoi dung; SCRUM-405 se mo rong. */
public interface UserDirectory {

    /** true neu ton tai nguoi dung co trang thai ACTIVE. */
    boolean existsActive(Long userId);
}
