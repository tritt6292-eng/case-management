package vn.casevault.user.service;

import java.util.List;

/** Du lieu sua tai khoan. Khong co username (GD-10) va khong co mat khau (doi mat khau di rieng). */
public record UserUpdateCommand(String fullName, String email, List<Long> roleIds) {
}
