package com.erasm.service;

import com.erasm.dto.response.AuditLogResponse;
import java.util.List;

public interface AuditLogService {

    /** Records a critical business action in the audit trail. */
    void log(String action, String entityName, Long entityId, String details);

    List<AuditLogResponse> getAllLogs();
}
