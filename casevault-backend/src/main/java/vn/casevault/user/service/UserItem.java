package vn.casevault.user.service;

import java.util.List;
import vn.casevault.user.domain.Role;
import vn.casevault.user.domain.User;

/** Dong danh sach nguoi dung (openapi: UserItem). Khong chua mat khau bam. */
public record UserItem(Long id, String username, String fullName, String email, String status, List<String> roles) {

    public static UserItem from(User u) {
        List<String> roleNames = u.getRoles().stream().map(Role::getName).sorted().toList();
        return new UserItem(u.getId(), u.getUsername(), u.getFullName(), u.getEmail(), u.getStatus(), roleNames);
    }
}
