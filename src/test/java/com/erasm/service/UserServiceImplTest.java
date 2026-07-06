package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.erasm.dto.request.ChangePasswordRequest;
import com.erasm.entity.Employee;
import com.erasm.entity.Role;
import com.erasm.entity.RoleName;
import com.erasm.entity.User;
import com.erasm.exception.ResourceInUseException;
import com.erasm.mapper.UserMapper;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.RoleRepository;
import com.erasm.repository.UserRepository;
import com.erasm.service.impl.UserServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;

    @BeforeEach
    void setUp() {
        Role role = new Role(RoleName.EMPLOYEE);
        user = new User();
        user.setId(1L);
        user.setEmail("test.user@example.com");
        user.setPassword("current-encoded-password");
        user.setRole(role);
        user.setEnabled(true);
    }

    @Test
    void changePassword_withCorrectCurrentPassword_updatesSuccessfully() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("correctOldPassword");
        request.setNewPassword("brandNewPassword123");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correctOldPassword", "current-encoded-password")).thenReturn(true);
        when(passwordEncoder.encode("brandNewPassword123")).thenReturn("new-encoded-password");

        userService.changePassword(1L, request);

        assertThat(user.getPassword()).isEqualTo("new-encoded-password");
    }

    @Test
    void changePassword_withWrongCurrentPassword_throwsBadCredentialsException() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("wrongPassword");
        request.setNewPassword("brandNewPassword123");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPassword", "current-encoded-password")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, request))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void deleteUser_withLinkedEmployeeProfile_throwsResourceInUseException() {
        Employee linkedEmployee = new Employee();
        linkedEmployee.setId(9L);
        linkedEmployee.setName("Priya Sharma");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(employeeRepository.findByUserId(1L)).thenReturn(Optional.of(linkedEmployee));

        assertThatThrownBy(() -> userService.deleteUser(1L))
                .isInstanceOf(ResourceInUseException.class)
                .hasMessageContaining("Priya Sharma")
                .hasMessageContaining("employee id 9");

        Mockito.verify(userRepository, Mockito.never()).delete(Mockito.any(User.class));
    }

    @Test
    void deleteUser_withNoLinkedEmployeeProfile_deletesSuccessfully() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(employeeRepository.findByUserId(1L)).thenReturn(Optional.empty());

        userService.deleteUser(1L);

        Mockito.verify(userRepository).delete(user);
    }
}
