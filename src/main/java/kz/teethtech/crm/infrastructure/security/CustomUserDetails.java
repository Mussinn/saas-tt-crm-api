package kz.teethtech.crm.infrastructure.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.UUID;
import kz.teethtech.crm.domain.identity.enums.UserStatusEnum;

public class CustomUserDetails implements UserDetails {
    private final UUID id;
    private final String username; // здесь хранится email
    private final String password;
    private final Collection<? extends GrantedAuthority> authorities;
    private final UserStatusEnum status;
    private final UUID organizationId;

    public CustomUserDetails(UUID id, String username, String password, Collection<? extends GrantedAuthority> authorities) {
        this(id, username, password, authorities, UserStatusEnum.ACTIVE, null);
    }

    public CustomUserDetails(UUID id, String username, String password, Collection<? extends GrantedAuthority> authorities,
                             UserStatusEnum status, UUID organizationId) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.authorities = authorities;
        this.status = status;
        this.organizationId = organizationId;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    // Эти методы обычно возвращают true в продакшене,
    // если вы не используете сложную систему блокировки аккаунтов
    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return status != UserStatusEnum.BLOCKED; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return status != UserStatusEnum.DISMISSED; }
}
