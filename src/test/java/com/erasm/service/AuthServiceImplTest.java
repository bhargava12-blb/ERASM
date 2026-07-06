package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.erasm.dto.request.LoginRequest;
import com.erasm.dto.request.RefreshTokenRequest;
import com.erasm.dto.request.RegisterRequest;
import com.erasm.dto.response.AuthResponse;
import com.erasm.entity.Employee;
import com.erasm.entity.Role;
import com.erasm.entity.RoleName;
import com.erasm.entity.User;
import com.erasm.exception.DuplicateResourceException;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.RoleRepository;
import com.erasm.repository.UserRepository;
import com.erasm.security.JwtUtil;
import com.erasm.service.impl.AuthServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuthServiceImpl authService;

    private Role employeeRole;
    private Role adminRole;

    @BeforeEach
    void setUp() {
        employeeRole = new Role(RoleName.EMPLOYEE);
        employeeRole.setId(1L);
        adminRole = new Role(RoleName.ADMIN);
        adminRole.setId(2L);
    }

    // ---------------------------------------------------------------- register

    @Test
    void register_withNewEmail_createsUserAndEmployeeProfile() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Kavya Nair");
        request.setEmail("kavya.nair@example.com");
        request.setPassword("SecurePass123");

        when(userRepository.existsByEmail("kavya.nair@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.EMPLOYEE)).thenReturn(Optional.of(employeeRole));
        when(passwordEncoder.encode("SecurePass123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(10L);
            return user;
        });
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("kavya.nair@example.com").password("encoded-password").authorities("ROLE_EMPLOYEE").build();
        when(userDetailsService.loadUserByUsername("kavya.nair@example.com")).thenReturn(userDetails);
        when(jwtUtil.generateToken(userDetails)).thenReturn("dummy-jwt-token");
        when(jwtUtil.generateRefreshToken(userDetails)).thenReturn("dummy-refresh-token");

        AuthResponse response = authService.register(request);

        assertThat(response.getToken()).isEqualTo("dummy-jwt-token");
        assertThat(response.getRefreshToken()).isEqualTo("dummy-refresh-token");
        assertThat(response.getEmail()).isEqualTo("kavya.nair@example.com");
        assertThat(response.getRole()).isEqualTo("EMPLOYEE");
    }

    @Test
    void register_withAlreadyRegisteredEmail_throwsDuplicateResourceException() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Kavya Nair");
        request.setEmail("existing@example.com");
        request.setPassword("SecurePass123");

        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void register_whenEmployeeRoleNotConfigured_throwsIllegalStateException() {
        // Guards against a broken deployment where DataSeeder never ran / the
        // EMPLOYEE role row is missing - self-registration must fail loudly,
        // not silently assign no role at all.
        RegisterRequest request = new RegisterRequest();
        request.setName("Kavya Nair");
        request.setEmail("kavya.nair@example.com");
        request.setPassword("SecurePass123");

        when(userRepository.existsByEmail("kavya.nair@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.EMPLOYEE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("EMPLOYEE role is not configured");
    }

    // ------------------------------------------------------------------- login

    @Test
    void login_withValidCredentials_returnsTokenPairAndUserRole() {
        LoginRequest request = new LoginRequest();
        request.setEmail("admin@erasm.com");
        request.setPassword("Admin@12345");

        User adminUser = new User();
        adminUser.setId(1L);
        adminUser.setEmail("admin@erasm.com");
        adminUser.setRole(adminRole);
        when(userRepository.findByEmail("admin@erasm.com")).thenReturn(Optional.of(adminUser));

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("admin@erasm.com").password("irrelevant").authorities("ROLE_ADMIN").build();
        when(userDetailsService.loadUserByUsername("admin@erasm.com")).thenReturn(userDetails);
        when(jwtUtil.generateToken(userDetails)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(userDetails)).thenReturn("refresh-token");

        AuthResponse response = authService.login(request);

        assertThat(response.getToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(response.getRole()).isEqualTo("ADMIN");
    }

    @Test
    void login_withWrongPassword_propagatesBadCredentialsExceptionFromAuthenticationManager() {
        LoginRequest request = new LoginRequest();
        request.setEmail("admin@erasm.com");
        request.setPassword("WrongPassword");

        org.mockito.Mockito.doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager).authenticate(any());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    // ------------------------------------------------------------- refreshToken

    @Test
    void refreshToken_withValidRefreshToken_rotatesBothTokens() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("valid-refresh-token");

        User user = new User();
        user.setId(1L);
        user.setEmail("admin@erasm.com");
        user.setRole(adminRole);

        when(jwtUtil.extractUsername("valid-refresh-token")).thenReturn("admin@erasm.com");
        when(userRepository.findByEmail("admin@erasm.com")).thenReturn(Optional.of(user));

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("admin@erasm.com").password("irrelevant").authorities("ROLE_ADMIN").build();
        when(userDetailsService.loadUserByUsername("admin@erasm.com")).thenReturn(userDetails);
        when(jwtUtil.isRefreshTokenValid("valid-refresh-token", userDetails)).thenReturn(true);
        when(jwtUtil.generateToken(userDetails)).thenReturn("new-access-token");
        when(jwtUtil.generateRefreshToken(userDetails)).thenReturn("new-refresh-token");

        AuthResponse response = authService.refreshToken(request);

        assertThat(response.getToken()).isEqualTo("new-access-token");
        assertThat(response.getRefreshToken()).isEqualTo("new-refresh-token");
        assertThat(response.getRole()).isEqualTo("ADMIN");
    }

    @Test
    void refreshToken_withMalformedToken_throwsBadCredentialsException() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("not-a-real-jwt");

        when(jwtUtil.extractUsername("not-a-real-jwt")).thenThrow(new RuntimeException("Malformed JWT"));

        assertThatThrownBy(() -> authService.refreshToken(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("Invalid or expired refresh token");
    }

    @Test
    void refreshToken_whenUserNoLongerExists_throwsBadCredentialsException() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("valid-looking-token");

        when(jwtUtil.extractUsername("valid-looking-token")).thenReturn("deleted.user@example.com");
        when(userRepository.findByEmail("deleted.user@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refreshToken(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("Invalid or expired refresh token");
    }

    @Test
    void refreshToken_whenTokenIsNotAValidRefreshToken_throwsBadCredentialsException() {
        // Covers the case of an access token (or an expired/tampered refresh
        // token) being replayed against this endpoint.
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("an-access-token-not-a-refresh-token");

        User user = new User();
        user.setId(1L);
        user.setEmail("admin@erasm.com");
        user.setRole(adminRole);

        when(jwtUtil.extractUsername("an-access-token-not-a-refresh-token")).thenReturn("admin@erasm.com");
        when(userRepository.findByEmail("admin@erasm.com")).thenReturn(Optional.of(user));

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("admin@erasm.com").password("irrelevant").authorities("ROLE_ADMIN").build();
        when(userDetailsService.loadUserByUsername("admin@erasm.com")).thenReturn(userDetails);
        when(jwtUtil.isRefreshTokenValid("an-access-token-not-a-refresh-token", userDetails)).thenReturn(false);

        assertThatThrownBy(() -> authService.refreshToken(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("Invalid or expired refresh token");
    }
}
