package vn.casevault.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Nguoi dung dang nhap kem quyen hieu luc. permissions: ma quyen -> own_only. */
public class AppUserDetails implements UserDetails {

    private final Long id;
    private final String username;
    private final String passwordHash;
    private final boolean active;
    private final Map<String, Boolean> permissions;
    private final String fullName;
    private final String email;
    private final List<String> roleNames;

    public AppUserDetails(Long id, String username, String passwordHash, boolean active,
                          Map<String, Boolean> permissions) {
        this(id, username, passwordHash, active, permissions, username, null, List.of());
    }

    public AppUserDetails(Long id, String username, String passwordHash, boolean active,
                          Map<String, Boolean> permissions, String fullName, String email, List<String> roleNames) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.active = active;
        this.permissions = permissions;
        this.fullName = fullName;
        this.email = email;
        this.roleNames = roleNames;
    }

    public Long getId() {
        return id;
    }

    /** Ho ten hien thi tren giao dien (frontend: currentUser). */
    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    /** Ten cac vai tro, sap theo ten (frontend chi dung mot vai tro nen thuong co 1 phan tu). */
    public List<String> getRoleNames() {
        return roleNames;
    }

    public Actor toActor() {
        return new Actor(id, permissions.keySet(),
                permissions.entrySet().stream().filter(Map.Entry::getValue)
                        .map(Map.Entry::getKey).collect(Collectors.toSet()));
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return permissions.keySet().stream().map(p -> new SimpleGrantedAuthority("PERM_" + p)).toList();
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    @Override public boolean isEnabled() { return active; }   // BR-10: tai khoan khoa khong dang nhap duoc
}
