package vn.casevault.user.web;

import java.util.List;

/** POST /admin/users (openapi: UserCreateForm). */
public record UserCreateForm(String username, String fullName, String email, String password, List<Long> roleIds) {
}
