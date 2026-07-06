package com.erasm.mapper;

import com.erasm.dto.response.AuditLogResponse;
import com.erasm.entity.AuditLog;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

    public AuditLogResponse toResponse(AuditLog auditLog) {
        if (auditLog == null) {
            return null;
        }
        AuditLogResponse response = new AuditLogResponse();
        response.setId(auditLog.getId());
        response.setAction(auditLog.getAction());
        response.setEntityName(auditLog.getEntityName());
        response.setEntityId(auditLog.getEntityId());
        response.setPerformedBy(auditLog.getPerformedBy());
        response.setTimestamp(auditLog.getTimestamp());
        response.setDetails(auditLog.getDetails());
        return response;
    }
}
