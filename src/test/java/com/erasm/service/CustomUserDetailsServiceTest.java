package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.erasm.entity.Role;
import com.erasm.entity.RoleName;
import com.erasm.entity.User;
import com.erasm.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * This bridges our User entity into Spring Security. Every other test in the
 * suite mocks this class out (as it should - it's a collaborator, not the
 * thing under test there), which meant it had zero *direct* coverage of its
 * own real logic: the ROLE_ prefixing and the enabled/disabled mapping.
 */
@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    private CustomUserDetailsService customUserDetailsService;

    @Test
    void loadUserByUsername_enabledAdmin_buildsUserDetailsWithRolePrefixedAuthority() {
        customUserDetailsService = new CustomUserDetailsService(userRepository);

        Role adminRole = new Role(RoleName.ADMIN);
        User user = new User();
        user.setEmail("admin@erasm.com");
        user.setPassword("encoded-password");
        user.setRole(adminRole);
        user.setEnabled(true);
        when(userRepository.findByEmail("admin@erasm.com")).thenReturn(Optional.of(user));

        UserDetails userDetails = customUserDetailsService.loadUserByUsername("admin@erasm.com");

        assertThat(userDetails.getUsername()).isEqualTo("admin@erasm.com");
        assertThat(userDetails.getPassword()).isEqualTo("encoded-password");
        assertThat(userDetails.isEnabled()).isTrue();
        assertThat(userDetails.getAuthorities())
                .extracting(Object::toString)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void loadUserByUsername_disabledUser_buildsDisabledUserDetails() {
        customUserDetailsService = new CustomUserDetailsService(userRepository);

        Role employeeRole = new Role(RoleName.EMPLOYEE);
        User user = new User();
        user.setEmail("kavya.nair@example.com");
        user.setPassword("encoded-password");
        user.setRole(employeeRole);
        user.setEnabled(false);
        when(userRepository.findByEmail("kavya.nair@example.com")).thenReturn(Optional.of(user));

        UserDetails userDetails = customUserDetailsService.loadUserByUsername("kavya.nair@example.com");

        assertThat(userDetails.isEnabled()).isFalse();
        assertThat(userDetails.getAuthorities())
                .extracting(Object::toString)
                .containsExactly("ROLE_EMPLOYEE");
    }

    @Test
    void loadUserByUsername_unknownEmail_throwsUsernameNotFoundException() {
        customUserDetailsService = new CustomUserDetailsService(userRepository);

        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customUserDetailsService.loadUserByUsername("nobody@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("No account found");
    }
}
