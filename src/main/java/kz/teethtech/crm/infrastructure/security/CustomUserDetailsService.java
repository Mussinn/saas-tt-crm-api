package kz.teethtech.crm.infrastructure.security;

import kz.teethtech.crm.domain.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmailWithRoles(email)
                .map(user -> new CustomUserDetails(
                        user.getId(),
                        user.getEmail(),
                        user.getPasswordHash(),
                        user.getRoles().stream()
                                .map(role -> new SimpleGrantedAuthority(role.getCode()))
                                .toList(),
                        user.getStatus(), user.getOrganization().getId()
                ))
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
    }

    public UserDetails loadUserById(java.util.UUID id) {
        return userRepository.findByIdWithRoles(id)
                .map(user -> new CustomUserDetails(user.getId(), user.getEmail(), user.getPasswordHash(),
                        user.getRoles().stream().map(role -> new SimpleGrantedAuthority(role.getCode())).toList(),
                        user.getStatus(), user.getOrganization().getId()))
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + id));
    }
}
