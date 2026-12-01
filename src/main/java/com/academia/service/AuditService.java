package com.academia.service;

import com.academia.model.AuditEntry;
import com.academia.model.User;
import com.academia.repository.AuditEntryRepository;
import com.academia.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditEntryRepository repository;
    private final UserRepository users;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AuditService(AuditEntryRepository repository, UserRepository users, ObjectMapper mapper, Clock clock) {
        this.repository = repository;
        this.users = users;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String username, UUID studentId, String entityType, UUID entityId,
                       String operation, Map<String, ?> before, Map<String, ?> after) {
        if (before != null && before.equals(after)) return;
        User actor = username == null ? null : users.findByUsernameIgnoreCase(username).orElseThrow();
        repository.save(new AuditEntry(clock.instant(), actor == null ? null : actor.id(),
                actor == null ? "SYSTEM" : actor.username(), studentId, entityType, entityId, operation,
                json(before), json(after)));
    }

    @Transactional(readOnly = true)
    public Page<AuditEntry> search(String entityType, UUID entityId, UUID userId,
                                   Instant from, Instant to, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (from != null && to != null && from.isAfter(to))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid audit filters");
        }
        Specification<AuditEntry> filter = (root, query, builder) -> builder.conjunction();
        if (entityType != null && !entityType.isBlank()) filter = filter.and((root, query, builder) -> builder.equal(root.get("entityType"), entityType));
        if (entityId != null) filter = filter.and((root, query, builder) -> builder.equal(root.get("entityId"), entityId));
        if (userId != null) filter = filter.and((root, query, builder) -> builder.equal(root.get("actorUserId"), userId));
        if (from != null) filter = filter.and((root, query, builder) -> builder.greaterThanOrEqualTo(root.get("occurredAt"), from));
        if (to != null) filter = filter.and((root, query, builder) -> builder.lessThanOrEqualTo(root.get("occurredAt"), to));
        return repository.findAll(filter, PageRequest.of(page, size, Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))));
    }

    private String json(Map<String, ?> value) {
        if (value == null) return null;
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize audit values", exception);
        }
    }
}
