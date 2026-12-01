package com.academia.controller;

import com.academia.dto.response.AuditEntryResponse;
import com.academia.dto.response.PageResponse;
import com.academia.service.AuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit-entries")
public class AuditController {
    private final AuditService service;
    private final ObjectMapper mapper;

    public AuditController(AuditService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    public PageResponse<AuditEntryResponse> findAll(@RequestParam(required = false) String entityType,
                                                     @RequestParam(required = false) UUID entityId,
                                                     @RequestParam(required = false) UUID userId,
                                                     @RequestParam(required = false) Instant from,
                                                     @RequestParam(required = false) Instant to,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(service.search(entityType, entityId, userId, from, to, page, size)
                .map(entry -> AuditEntryResponse.from(entry, mapper)));
    }
}
