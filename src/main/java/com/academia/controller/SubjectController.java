package com.academia.controller;

import com.academia.dto.request.ChangeSubjectStatusRequest;
import com.academia.dto.request.CreateSubjectRequest;
import com.academia.dto.request.UpdateSubjectRequest;
import com.academia.dto.response.PageResponse;
import com.academia.dto.response.SubjectResponse;
import com.academia.model.SubjectStatus;
import com.academia.service.SubjectService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subjects")
public class SubjectController {
    private final SubjectService service;

    public SubjectController(SubjectService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<SubjectResponse> findAll(@RequestParam(required = false) SubjectStatus status,
                                                 @RequestParam(required = false) String search,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(service.findAll(status, search, page, size).map(SubjectResponse::from));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse create(@Valid @RequestBody CreateSubjectRequest request, Authentication authentication) {
        return SubjectResponse.from(service.create(authentication.getName(), request.name(), request.description()));
    }

    @GetMapping("/{subjectId}")
    public SubjectResponse findById(@PathVariable UUID subjectId) {
        return SubjectResponse.from(service.findById(subjectId));
    }

    @PatchMapping("/{subjectId}")
    public SubjectResponse update(@PathVariable UUID subjectId, @Valid @RequestBody UpdateSubjectRequest request, Authentication authentication) {
        return SubjectResponse.from(service.update(authentication.getName(), subjectId, request.name(), request.description()));
    }

    @PatchMapping("/{subjectId}/status")
    public SubjectResponse changeStatus(@PathVariable UUID subjectId,
                                        @Valid @RequestBody ChangeSubjectStatusRequest request, Authentication authentication) {
        return SubjectResponse.from(service.changeStatus(authentication.getName(), subjectId, request.status()));
    }
}
