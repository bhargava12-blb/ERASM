package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.entity.Employee;
import com.erasm.entity.Project;
import com.erasm.entity.ResourceRequest;
import com.erasm.entity.ResourceRequestSkill;
import com.erasm.entity.RequestStatus;
import com.erasm.entity.Role;
import com.erasm.entity.RoleName;
import com.erasm.entity.Skill;
import com.erasm.entity.User;
import com.erasm.entity.Allocation;
import com.erasm.entity.AllocationStatus;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.ProjectRepository;
import com.erasm.repository.ResourceRequestRepository;
import com.erasm.repository.RoleRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.repository.UserRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Guards against LazyInitializationException regressions.
 *
 * With spring.jpa.open-in-view=false, any service method that maps an entity's
 * lazy-loaded relationships (e.g. ResourceRequest -> Project, Allocation -> Employee)
 * MUST be wrapped in @Transactional, or the Hibernate session closes before the
 * mapper runs and the call fails with a 500 error.
 *
 * This test seeds real data through real repositories (no mocks) and hits the
 * endpoints exactly as a browser/Swagger client would, so it exercises the full
 * entity-to-DTO mapping path end-to-end.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LazyLoadingRegressionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ResourceRequestRepository resourceRequestRepository;

    @Autowired
    private AllocationRepository allocationRepository;

    private Long projectId;

    @BeforeEach
    void seedData() {
        Role employeeRole = roleRepository.findByName(RoleName.EMPLOYEE)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.EMPLOYEE)));

        User user = new User();
        user.setEmail("lazy.test." + System.nanoTime() + "@example.com");
        user.setPassword("irrelevant-for-this-test");
        user.setRole(employeeRole);
        user.setEnabled(true);
        User savedUser = userRepository.save(user);

        Employee employee = new Employee();
        employee.setName("Lazy Load Test Employee");
        employee.setUser(savedUser);
        Employee savedEmployee = employeeRepository.save(employee);

        Skill skill = skillRepository.findByNameIgnoreCase("Java")
                .orElseGet(() -> skillRepository.save(new Skill("Java")));

        Project project = new Project();
        project.setName("Lazy Load Test Project");
        project.setClientName("Test Client");
        Project savedProject = projectRepository.save(project);
        projectId = savedProject.getId();

        ResourceRequest resourceRequest = new ResourceRequest();
        resourceRequest.setProject(savedProject);
        resourceRequest.setStatus(RequestStatus.SUBMITTED);

        ResourceRequestSkill requiredSkill = new ResourceRequestSkill();
        requiredSkill.setResourceRequest(resourceRequest);
        requiredSkill.setSkill(skill);
        requiredSkill.setRequiredCount(2);
        resourceRequest.getRequiredSkills().add(requiredSkill);

        resourceRequestRepository.save(resourceRequest);

        Allocation allocation = new Allocation();
        allocation.setEmployee(savedEmployee);
        allocation.setProject(savedProject);
        allocation.setAllocationPercentage(50.0);
        allocation.setStartDate(LocalDate.now());
        allocation.setStatus(AllocationStatus.ACTIVE);
        allocationRepository.save(allocation);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllResourceRequests_doesNotThrowLazyInitializationException() throws Exception {
        mockMvc.perform(get("/resource-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectName").exists())
                .andExpect(jsonPath("$[0].requiredSkills[0].skillName").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllAllocations_doesNotThrowLazyInitializationException() throws Exception {
        mockMvc.perform(get("/allocations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeName").exists())
                .andExpect(jsonPath("$[0].projectName").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllEmployees_doesNotThrowLazyInitializationException() throws Exception {
        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getProjectAllocationReport_doesNotThrowLazyInitializationException() throws Exception {
        mockMvc.perform(get("/reports/project-allocation/" + projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allocations[0].employeeName").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getSkillReport_doesNotThrowLazyInitializationException() throws Exception {
        mockMvc.perform(get("/reports/skills"))
                .andExpect(status().isOk());
    }
}
