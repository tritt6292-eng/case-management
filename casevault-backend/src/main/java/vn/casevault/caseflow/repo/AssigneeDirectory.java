package vn.casevault.caseflow.repo;

import java.util.List;
import vn.casevault.caseflow.service.AssigneeOption;

/** Danh sach tai khoan dang hoat dong, de chon nguoi phu trach thay vi go ten tu do. */
public interface AssigneeDirectory {

    List<AssigneeOption> listActive();
}
