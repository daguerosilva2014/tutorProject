package com.academia.dto.response;

import com.academia.model.AuditEntry;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

public record AuditEntryResponse(UUID id, Instant occurredAt, UUID actorUserId, String actorName,
                                 UUID studentId, String entityType, UUID entityId, String operation,
                                 JsonNode before, JsonNode after) {
    public static AuditEntryResponse from(AuditEntry entry, ObjectMapper mapper) {
        try {
            return new AuditEntryResponse(entry.id(), entry.occurredAt(), entry.actorUserId(), entry.actorName(),
                    entry.studentId(), entry.entityType(), entry.entityId(), entry.operation(),
                    entry.beforeState() == null ? null : mapper.readTree(entry.beforeState()),
                    entry.afterState() == null ? null : mapper.readTree(entry.afterState()));
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid stored audit entry", exception);
        }
    }
}
