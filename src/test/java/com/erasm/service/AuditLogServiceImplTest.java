package com.erasm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.erasm.dto.response.AuditLogResponse;
import com.erasm.entity.AuditLog;
import com.erasm.mapper.AuditLogMapper;
import com.erasm.repository.AuditLogRepository;
import com.erasm.service.impl.AuditLogServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceImplTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private AuditLogMapper auditLogMapper;

    private AuditLogServiceImpl auditLogService;

    @AfterEach
    void clearSecurityContext() {
        // AuditLogServiceImpl reads the currently authenticated user from the
        // static SecurityContextHolder - always clear it so state never leaks
        // into other tests running in the same JVM.
        SecurityContextHolder.clearContext();
    }

    @Test
    void log_whenUserIsAuthenticated_recordsThatUsernameAsPerformedBy() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("kavya.nair@example.com", null, List.of()));
        auditLogService = new AuditLogServiceImpl(auditLogRepository, auditLogMapper);

        auditLogService.log("APPROVE", "ResourceRequest", 8L, "Resource request approved");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();
        assertThat(saved.getAction()).isEqualTo("APPROVE");
        assertThat(saved.getEntityName()).isEqualTo("ResourceRequest");
        assertThat(saved.getEntityId()).isEqualTo(8L);
        assertThat(saved.getPerformedBy()).isEqualTo("kavya.nair@example.com");
        assertThat(saved.getDetails()).isEqualTo("Resource request approved");
        assertThat(saved.getTimestamp()).isNotNull();
    }

    @Test
    void log_whenNoAuthenticationPresent_recordsSystemAsPerformedBy() {
        SecurityContextHolder.clearContext(); // ensure no authentication is set
        auditLogService = new AuditLogServiceImpl(auditLogRepository, auditLogMapper);

        auditLogService.log("SEED", "Role", 1L, "Default roles seeded on startup");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getPerformedBy()).isEqualTo("SYSTEM");
    }

    @Test
    void log_whenAuthenticationExistsButIsNotAuthenticated_recordsSystemAsPerformedBy() {
        UsernamePasswordAuthenticationToken unauthenticated =
                new UsernamePasswordAuthenticationToken("someone", null);
        unauthenticated.setAuthenticated(false);
        SecurityContextHolder.getContext().setAuthentication(unauthenticated);
        auditLogService = new AuditLogServiceImpl(auditLogRepository, auditLogMapper);

        auditLogService.log("LOGIN_ATTEMPT", "User", null, "Anonymous action");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getPerformedBy()).isEqualTo("SYSTEM");
    }

    @Test
    void getAllLogs_returnsLogsMappedToResponses_mostRecentFirst() {
        auditLogService = new AuditLogServiceImpl(auditLogRepository, auditLogMapper);

        AuditLog log1 = new AuditLog();
        log1.setId(2L);
        log1.setAction("REFRESH_TOKEN");
        log1.setTimestamp(LocalDateTime.now());

        AuditLog log2 = new AuditLog();
        log2.setId(1L);
        log2.setAction("ASSIGN_ROLE");
        log2.setTimestamp(LocalDateTime.now().minusMinutes(5));

        when(auditLogRepository.findAllByOrderByTimestampDesc()).thenReturn(List.of(log1, log2));

        AuditLogResponse response1 = new AuditLogResponse();
        response1.setId(2L);
        response1.setAction("REFRESH_TOKEN");
        AuditLogResponse response2 = new AuditLogResponse();
        response2.setId(1L);
        response2.setAction("ASSIGN_ROLE");

        when(auditLogMapper.toResponse(log1)).thenReturn(response1);
        when(auditLogMapper.toResponse(log2)).thenReturn(response2);

        List<AuditLogResponse> result = auditLogService.getAllLogs();

        assertThat(result).extracting(AuditLogResponse::getAction)
                .containsExactly("REFRESH_TOKEN", "ASSIGN_ROLE");
    }

    @Test
    void getAllLogs_whenNoLogsExist_returnsEmptyList() {
        auditLogService = new AuditLogServiceImpl(auditLogRepository, auditLogMapper);
        when(auditLogRepository.findAllByOrderByTimestampDesc()).thenReturn(List.of());

        assertThat(auditLogService.getAllLogs()).isEmpty();
    }
}
