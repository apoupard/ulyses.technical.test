package com.septeo.ulyses.technical.test.security;

import com.septeo.ulyses.technical.test.entity.AppUser;
import com.septeo.ulyses.technical.test.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link JpaUserDetailsService}.
 */
class JpaUserDetailsServiceTest {

    private final AppUserRepository repo = mock(AppUserRepository.class);
    private final JpaUserDetailsService service = new JpaUserDetailsService(repo);

    @Test
    void mapsAppUserToUserDetailsWithRolePrefix() {
        AppUser stored = new AppUser(1L, "admin", "$2a$10$hash", "ADMIN");
        when(repo.findByUsername("admin")).thenReturn(Optional.of(stored));

        UserDetails details = service.loadUserByUsername("admin");

        assertThat(details.getUsername()).isEqualTo("admin");
        assertThat(details.getPassword()).isEqualTo("$2a$10$hash");
        assertThat(details.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void throwsWhenUserMissing() {
        when(repo.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("ghost"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("ghost");
    }
}
