package vn.casevault.user.web;

import java.util.List;

/** POST /admin/users/{userId} (openapi: UserUpdateForm). Khong co username (GD-10). */
public record UserUpdateForm(String fullName, String email, List<Long> roleIds) {
}
