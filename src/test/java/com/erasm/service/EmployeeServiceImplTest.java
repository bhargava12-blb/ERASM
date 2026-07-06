package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.erasm.dto.request.EmployeeSkillRequest;
import com.erasm.dto.response.EmployeeSkillResponse;
import com.erasm.entity.Allocation;
import com.erasm.entity.Employee;
import com.erasm.entity.EmployeeSkill;
import com.erasm.entity.Skill;
import com.erasm.entity.SkillLevel;
import com.erasm.exception.DuplicateResourceException;
import com.erasm.exception.EmployeeNotFoundException;
import com.erasm.exception.ResourceInUseException;
import com.erasm.mapper.EmployeeMapper;
import com.erasm.repository.AllocationRepository;
import com.erasm.repository.CertificationRepository;
import com.erasm.repository.EmployeeRepository;
import com.erasm.repository.EmployeeSkillRepository;
import com.erasm.repository.SkillRepository;
import com.erasm.repository.UserRepository;
import com.erasm.service.impl.EmployeeServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private EmployeeSkillRepository employeeSkillRepository;

    @Mock
    private CertificationRepository certificationRepository;

    @Mock
    private AllocationRepository allocationRepository;

    @Mock
    private EmployeeMapper employeeMapper;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    private Employee employee;
    private Skill javaSkill;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        employee.setId(1L);
        employee.setName("Arjun Rao");

        javaSkill = new Skill("Java");
        javaSkill.setId(2L);
    }

    @Test
    void addSkillToEmployee_newSkill_savesSuccessfully() {
        EmployeeSkillRequest request = new EmployeeSkillRequest();
        request.setSkillId(2L);
        request.setLevel(SkillLevel.ADVANCED);
        request.setExperienceYears(5);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(skillRepository.findById(2L)).thenReturn(Optional.of(javaSkill));
        when(employeeSkillRepository.findByEmployeeIdAndSkillId(1L, 2L)).thenReturn(Optional.empty());
        when(employeeSkillRepository.save(any(EmployeeSkill.class))).thenAnswer(inv -> inv.getArgument(0));

        EmployeeSkillResponse mapped = new EmployeeSkillResponse();
        mapped.setSkillName("Java");
        mapped.setLevel("ADVANCED");
        when(employeeMapper.toSkillResponse(any(EmployeeSkill.class))).thenReturn(mapped);

        EmployeeSkillResponse response = employeeService.addSkillToEmployee(1L, request);

        assertThat(response.getSkillName()).isEqualTo("Java");
        assertThat(response.getLevel()).isEqualTo("ADVANCED");
    }

    @Test
    void addSkillToEmployee_duplicateSkill_throwsDuplicateResourceException() {
        EmployeeSkillRequest request = new EmployeeSkillRequest();
        request.setSkillId(2L);
        request.setLevel(SkillLevel.INTERMEDIATE);

        EmployeeSkill existing = new EmployeeSkill();
        existing.setId(50L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(skillRepository.findById(2L)).thenReturn(Optional.of(javaSkill));
        when(employeeSkillRepository.findByEmployeeIdAndSkillId(1L, 2L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> employeeService.addSkillToEmployee(1L, request))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void getEmployeeById_withUnknownId_throwsEmployeeNotFoundException() {
        when(employeeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeById(999L))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void deleteEmployee_withExistingAllocations_throwsResourceInUseException() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(allocationRepository.findByEmployeeId(1L)).thenReturn(List.of(new Allocation()));

        assertThatThrownBy(() -> employeeService.deleteEmployee(1L))
                .isInstanceOf(ResourceInUseException.class)
                .hasMessageContaining("Arjun Rao");

        Mockito.verify(employeeRepository, Mockito.never()).delete(Mockito.any(Employee.class));
    }

    @Test
    void deleteEmployee_withNoAllocations_deletesSuccessfully() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(allocationRepository.findByEmployeeId(1L)).thenReturn(List.of());

        employeeService.deleteEmployee(1L);

        Mockito.verify(employeeRepository).delete(employee);
    }
}
