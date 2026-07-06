package com.erasm.service.impl;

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
import com.erasm.service.AuditLogService;
import com.erasm.service.AuthService;
import com.erasm.service.CustomUserDetailsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final AuditLogService auditLogService;

    public AuthServiceImpl(UserRepository userRepository,
                            EmployeeRepository employeeRepository,
                            RoleRepository roleRepository,
                            PasswordEncoder passwordEncoder,
                            AuthenticationManager authenticationManager,
                            JwtUtil jwtUtil,
                            CustomUserDetailsService userDetailsService,
                            AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        Role employeeRole = roleRepository.findByName(RoleName.EMPLOYEE)
                .orElseThrow(() -> new IllegalStateException("EMPLOYEE role is not configured. Please contact the administrator."));

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(employeeRole);
        user.setEnabled(true);
        User savedUser = userRepository.save(user);

        Employee employee = new Employee();
        employee.setName(request.getName());
        employee.setUser(savedUser);
        employeeRepository.save(employee);

        logger.info("New user registered with role {}", employeeRole.getName());
        auditLogService.log("REGISTER", "User", savedUser.getId(), "New account self-registered");

        UserDetails userDetails = userDetailsService.loadUserByUsername(savedUser.getEmail());
        String token = jwtUtil.generateToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        return new AuthResponse(token, refreshToken, savedUser.getEmail(), employeeRole.getName().name());
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalStateException("User could not be loaded after authentication"));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        logger.info("User logged in successfully");
        auditLogService.log("LOGIN", "User", user.getId(), "User logged in");

        return new AuthResponse(token, refreshToken, user.getEmail(), user.getRole().getName().name());
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String suppliedRefreshToken = request.getRefreshToken();

        String username;
        try {
            username = jwtUtil.extractUsername(suppliedRefreshToken);
        } catch (Exception ex) {
            logger.warn("Refresh token could not be parsed: {}", ex.getMessage());
            throw new BadCredentialsException("Invalid or expired refresh token");
        }

        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired refresh token"));

        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

        if (!jwtUtil.isRefreshTokenValid(suppliedRefreshToken, userDetails)) {
            logger.warn("Refresh token failed validation for user id {}", user.getId());
            throw new BadCredentialsException("Invalid or expired refresh token");
        }

        // Rotate both tokens: issue a brand new access token AND a brand new
        // refresh token, so the old refresh token is effectively single-use.
        String newAccessToken = jwtUtil.generateToken(userDetails);
        String newRefreshToken = jwtUtil.generateRefreshToken(userDetails);

        logger.info("Access token refreshed successfully");
        auditLogService.log("REFRESH_TOKEN", "User", user.getId(), "Access token refreshed via refresh token");

        return new AuthResponse(newAccessToken, newRefreshToken, user.getEmail(), user.getRole().getName().name());
    }
}
