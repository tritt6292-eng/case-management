package vn.casevault.security;

import java.util.Collection;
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

    public AppUserDetails(Long id, String username, String passwordHash, boolean active,
                          Map<String, Boolean> permissions) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.active = active;
        this.permissions = permissions;
    }

    public Long getId() {
        return id;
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
