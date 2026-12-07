package vn.casevault.user.service;

import java.util.List;

/** Du lieu tao tai khoan (FR-AUTH-06, 07). */
public record UserCreateCommand(String username, String fullName, String email, String password, List<Long> roleIds) {
}
