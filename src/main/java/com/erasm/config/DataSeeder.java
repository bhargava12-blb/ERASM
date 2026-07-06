package com.erasm.config;

import com.erasm.entity.Employee;
import com.erasm.entity.Role;
import com.erasm.entity.RoleName;
import com.erasm.entity.Skill;
import com.erasm.entity.User;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.RoleRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the five fixed roles, a default Administrator account and a starter
 * skill catalog on application startup, so the API is immediately usable
 * through Swagger UI without needing to hand-craft SQL first.
 *
 * The default admin credentials are printed to the console log ONLY the
 * first time the roles table is empty (i.e. a fresh database). Change the
 * password immediately after first login in a real deployment.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataSeeder.class);
    private static final String DEFAULT_ADMIN_EMAIL = "admin@erasm.com";
    private static final String DEFAULT_ADMIN_PASSWORD = "Admin@12345";

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final SkillRepository skillRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(RoleRepository roleRepository,
                       UserRepository userRepository,
                       EmployeeRepository employeeRepository,
                       SkillRepository skillRepository,
                       PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.skillRepository = skillRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedRoles();
        seedDefaultAdmin();
        seedSkillCatalog();
    }

    private void seedRoles() {
        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName).orElseGet(() -> {
                logger.info("Seeding role {}", roleName);
                return roleRepository.save(new Role(roleName));
            });
        }
    }

    private void seedDefaultAdmin() {
        if (userRepository.existsByEmail(DEFAULT_ADMIN_EMAIL)) {
            return;
        }

        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role must be seeded before the default admin user"));

        User admin = new User();
        admin.setEmail(DEFAULT_ADMIN_EMAIL);
        admin.setPassword(passwordEncoder.encode(DEFAULT_ADMIN_PASSWORD));
        admin.setRole(adminRole);
        admin.setEnabled(true);
        User savedAdmin = userRepository.save(admin);

        Employee adminProfile = new Employee();
        adminProfile.setName("System Administrator");
        adminProfile.setDepartment("Administration");
        adminProfile.setDesignation("Administrator");
        adminProfile.setUser(savedAdmin);
        employeeRepository.save(adminProfile);

        logger.info("=================================================================");
        logger.info(" Default ADMIN account created");
        logger.info(" Email    : {}", DEFAULT_ADMIN_EMAIL);
        logger.info(" Password : (shown once below - not written to the log file)");
        logger.info(" Please change this password after your first login.");
        logger.info("=================================================================");
        // Deliberately uses System.out, not the logger: passwords must never be
        // written to application logs (see Non-Functional Requirements > Logging).
        // This one-time console line is only so a developer can log in locally
        // the very first time; it never touches the persisted log output.
        System.out.println("Default ADMIN password (first run only): " + DEFAULT_ADMIN_PASSWORD);
    }

    private void seedSkillCatalog() {
        String[] defaultSkills = {"Java", "Spring Boot", "React", "Angular", "AWS", "Azure"};
        for (String skillName : defaultSkills) {
            if (!skillRepository.existsByNameIgnoreCase(skillName)) {
                skillRepository.save(new Skill(skillName));
            }
        }
    }
}
