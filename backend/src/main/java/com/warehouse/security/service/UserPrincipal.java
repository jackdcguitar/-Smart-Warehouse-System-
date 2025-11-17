package com.warehouse.security.service;

import com.warehouse.entity.mysql.Role;
import com.warehouse.entity.mysql.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
public class UserPrincipal implements UserDetails {

    private Long id;
    private String username;
    private String password;
    private String email;
    private String fullName;
    private boolean enabled;
    private boolean accountNonLocked;
    private Collection<? extends GrantedAuthority> authorities;

    public static UserPrincipal create(User user) {
        List<GrantedAuthority> authorities = user.getRoles().stream()
                .flatMap(role -> {
                    // Add role
                    List<GrantedAuthority> auths = List.of(new SimpleGrantedAuthority(role.getRoleCode()));

                    // Add permissions
                    if (role.getPermissions() != null) {
                        List<GrantedAuthority> perms = role.getPermissions().stream()
                                .map(permission -> new SimpleGrantedAuthority(permission.getPermissionCode()))
                                .collect(Collectors.toList());
                        auths = new java.util.ArrayList<>(auths);
                        auths.addAll(perms);
                    }
                    return auths.stream();
                })
                .distinct()
                .collect(Collectors.toList());

        return new UserPrincipal(
                user.getId(),
                user.getUsername(),
                user.getPassword(),
                user.getEmail(),
                user.getFullName(),
                user.getEnabled(),
                user.getAccountNonLocked(),
                authorities
        );
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
