package com.erasm.service.impl;

import com.erasm.dto.request.AssignRoleRequest;
import com.erasm.dto.request.ChangePasswordRequest;
import com.erasm.dto.request.UpdateUserRequest;
import com.erasm.dto.response.UserResponse;
import com.erasm.entity.Employee;
import com.erasm.entity.Role;
import com.erasm.entity.User;
import com.erasm.exception.DuplicateResourceException;
import com.erasm.exception.ResourceInUseException;
import com.erasm.exception.UserNotFoundException;
import com.erasm.mapper.UserMapper;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.RoleRepository;
import com.erasm.repository.UserRepository;
import com.erasm.service.AuditLogService;
import com.erasm.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmployeeRepository employeeRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserServiceImpl(UserRepository userRepository,
                            RoleRepository roleRepository,
                            EmployeeRepository employeeRepository,
                            UserMapper userMapper,
                            PasswordEncoder passwordEncoder,
                            AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.employeeRepository = employeeRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(userMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return userMapper.toResponse(findUserOrThrow(id));
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        User user = findUserOrThrow(id);

        if (request.getEmail() != null && !request.getEmail().equalsIgnoreCase(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new DuplicateResourceException("Another account already uses this email");
            }
            user.setEmail(request.getEmail());
        }

        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }

        User updated = userRepository.save(user);
        logger.info("User account updated");
        auditLogService.log("UPDATE", "User", id, "User account details updated");
        return userMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = findUserOrThrow(id);

        Optional<Employee> linkedEmployee = employeeRepository.findByUserId(id);
        if (linkedEmployee.isPresent()) {
            throw new ResourceInUseException(
                    "Cannot delete this user because employee profile '" + linkedEmployee.get().getName()
                            + "' (employee id " + linkedEmployee.get().getId() + ") is linked to this account. "
                            + "Delete that employee profile first (DELETE /employees/" + linkedEmployee.get().getId()
                            + "), or disable this account instead using PUT /users/" + id + " with { \"enabled\": false }.");
        }

        userRepository.delete(user);
        logger.info("User account deleted");
        auditLogService.log("DELETE", "User", id, "User account deleted");
    }

    @Override
    @Transactional
    public UserResponse assignRole(Long id, AssignRoleRequest request) {
        User user = findUserOrThrow(id);
        Role role = roleRepository.findByName(request.getRole())
                .orElseThrow(() -> new IllegalStateException("Requested role is not configured in the system"));
        user.setRole(role);
        User updated = userRepository.save(user);
        logger.info("Role {} assigned to user", request.getRole());
        auditLogService.log("ASSIGN_ROLE", "User", id, "Role changed to " + request.getRole());
        return userMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request) {
        User user = findUserOrThrow(id);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        logger.info("Password changed for user");
        auditLogService.log("CHANGE_PASSWORD", "User", id, "Password changed");
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("No user found with id " + id));
    }
}
