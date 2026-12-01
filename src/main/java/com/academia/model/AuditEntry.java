package com.academia.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_entries")
public class AuditEntry {
    @Id
    private UUID id;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
    @Column(name = "actor_user_id")
    private UUID actorUserId;
    @Column(name = "actor_name", nullable = false, length = 120)
    private String actorName;
    @Column(name = "student_id")
    private UUID studentId;
    @Column(name = "entity_type", nullable = false, length = 40)
    private String entityType;
    @Column(name = "entity_id", nullable = false)
    private UUID entityId;
    @Column(nullable = false, length = 40)
    private String operation;
    @Column(name = "before_state", columnDefinition = "TEXT")
    private String beforeState;
    @Column(name = "after_state", columnDefinition = "TEXT")
    private String afterState;

    protected AuditEntry() {}

    public AuditEntry(Instant occurredAt, UUID actorUserId, String actorName, UUID studentId,
                      String entityType, UUID entityId, String operation, String beforeState, String afterState) {
        this.id = UUID.randomUUID();
        this.occurredAt = occurredAt;
        this.actorUserId = actorUserId;
        this.actorName = actorName;
        this.studentId = studentId;
        this.entityType = entityType;
        this.entityId = entityId;
        this.operation = operation;
        this.beforeState = beforeState;
        this.afterState = afterState;
    }

    public UUID id() { return id; }
    public Instant occurredAt() { return occurredAt; }
    public UUID actorUserId() { return actorUserId; }
    public String actorName() { return actorName; }
    public UUID studentId() { return studentId; }
    public String entityType() { return entityType; }
    public UUID entityId() { return entityId; }
    public String operation() { return operation; }
    public String beforeState() { return beforeState; }
    public String afterState() { return afterState; }
}
