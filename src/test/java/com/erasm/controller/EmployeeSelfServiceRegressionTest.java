package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.request.EmployeeRequest;
import com.erasm.dto.request.EmployeeSkillRequest;
import com.erasm.entity.Employee;
import com.erasm.entity.Role;
import com.erasm.entity.RoleName;
import com.erasm.entity.Skill;
import com.erasm.entity.SkillLevel;
import com.erasm.entity.User;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.RoleRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guards against a real regression: @PreAuthorize("... or @employeeSecurity.isSelf(...)")
 * runs BEFORE the controller's @Transactional boundary starts, so touching a lazy
 * entity relation inside that check throws LazyInitializationException (500) even
 * though the exact same relation is perfectly safe to read once inside a real
 * @Transactional service method.
 *
 * Every previous security test used an Admin-style role, where hasRole('ADMIN')
 * short-circuits the 'or' and isSelf() never actually executes - so this class of
 * bug only surfaces when an EMPLOYEE calls their own self-service endpoints, which
 * is exactly what this test does with real seeded data (no mocks).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmployeeSelfServiceRegressionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private SkillRepository skillRepository;

    private Long employeeId;
    private static final String EMPLOYEE_EMAIL = "self.service.test@example.com";

    @BeforeEach
    void seedSelfServiceEmployee() {
        Role employeeRole = roleRepository.findByName(RoleName.EMPLOYEE)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.EMPLOYEE)));

        User user = new User();
        user.setEmail(EMPLOYEE_EMAIL);
        user.setPassword("irrelevant-for-this-test");
        user.setRole(employeeRole);
        user.setEnabled(true);
        User savedUser = userRepository.save(user);

        Employee employee = new Employee();
        employee.setName("Self Service Test Employee");
        employee.setUser(savedUser);
        Employee savedEmployee = employeeRepository.save(employee);
        employeeId = savedEmployee.getId();

        skillRepository.findByNameIgnoreCase("Java")
                .orElseGet(() -> skillRepository.save(new Skill("Java")));
    }

    @Test
    @WithMockUser(username = EMPLOYEE_EMAIL, roles = "EMPLOYEE")
    void employeeViewingOwnProfile_doesNotThrowLazyInitializationException() throws Exception {
        mockMvc.perform(get("/employees/" + employeeId))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = EMPLOYEE_EMAIL, roles = "EMPLOYEE")
    void employeeUpdatingOwnProfile_doesNotThrowLazyInitializationException() throws Exception {
        EmployeeRequest request = new EmployeeRequest();
        request.setName("Self Service Test Employee");
        request.setDepartment("Engineering");
        request.setDesignation("Software Engineer");

        mockMvc.perform(put("/employees/" + employeeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = EMPLOYEE_EMAIL, roles = "EMPLOYEE")
    void employeeAddingOwnSkill_doesNotThrowLazyInitializationException() throws Exception {
        Skill javaSkill = skillRepository.findByNameIgnoreCase("Java").orElseThrow();

        EmployeeSkillRequest request = new EmployeeSkillRequest();
        request.setSkillId(javaSkill.getId());
        request.setLevel(SkillLevel.ADVANCED);
        request.setExperienceYears(4);

        mockMvc.perform(post("/employees/" + employeeId + "/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "someone.else@example.com", roles = "EMPLOYEE")
    void differentEmployeeTryingToEditSomeoneElsesProfile_isForbiddenNotServerError() throws Exception {
        EmployeeRequest request = new EmployeeRequest();
        request.setName("Malicious Edit Attempt");

        mockMvc.perform(put("/employees/" + employeeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }
}
