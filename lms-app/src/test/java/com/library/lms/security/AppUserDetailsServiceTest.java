package com.library.lms.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.library.lms.model.AppUser;
import com.library.lms.model.Role;
import com.library.lms.repository.AppUserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
class AppUserDetailsServiceTest {

    @Mock
    private AppUserRepository appUserRepository;
    @InjectMocks
    private AppUserDetailsService appUserDetailsService;

    @Test
    void shouldLoadUserDetails() {
        AppUser u = new AppUser();
        u.setUsername("member");
        u.setPassword("hash");
        u.setRole(Role.MEMBER);
        when(appUserRepository.findByUsername("member")).thenReturn(Optional.of(u));

        var details = appUserDetailsService.loadUserByUsername("member");

        assertThat(details.getUsername()).isEqualTo("member");
        assertThat(details.getPassword()).isEqualTo("hash");
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_MEMBER");
    }

    @Test
    void shouldThrowWhenUserMissing() {
        when(appUserRepository.findByUsername("none")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appUserDetailsService.loadUserByUsername("none"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
