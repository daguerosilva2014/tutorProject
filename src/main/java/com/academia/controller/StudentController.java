package com.academia.controller;

import com.academia.dto.request.ChangeStudentStatusRequest;
import com.academia.dto.request.CreateStudentRequest;
import com.academia.dto.request.UpdateStudentRequest;
import com.academia.dto.response.StudentResponse;
import com.academia.dto.response.PageResponse;
import com.academia.dto.response.StudentHistoryItem;
import com.academia.model.StudentStatus;
import com.academia.service.StudentService;
import com.academia.service.StudentHistoryService;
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

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {
    private final StudentService studentService;
    private final StudentHistoryService historyService;

    public StudentController(StudentService studentService, StudentHistoryService historyService) {
        this.studentService = studentService;
        this.historyService = historyService;
    }

    @GetMapping
    public PageResponse<StudentResponse> findAll(
            @RequestParam(required = false) StudentStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return PageResponse.from(studentService.findAll(status, search, page, size).map(StudentResponse::from));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse create(@Valid @RequestBody CreateStudentRequest request, Authentication authentication) {
        return StudentResponse.from(studentService.create(authentication.getName(), request.name(), request.contactNumber(), request.notes()));
    }

    @GetMapping("/{studentId}")
    public StudentResponse findById(@PathVariable UUID studentId) {
        return StudentResponse.from(studentService.findById(studentId));
    }

    @GetMapping("/{studentId}/history")
    public PageResponse<StudentHistoryItem> history(@PathVariable UUID studentId,
                                                     @RequestParam(required = false) Instant from,
                                                     @RequestParam(required = false) Instant to,
                                                     @RequestParam(required = false) String type,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size,
                                                     @RequestParam(defaultValue = "desc") String sort,
                                                     Authentication authentication) {
        return historyService.find(authentication.getName(), studentId, from, to, type, page, size, sort);
    }

    @PatchMapping("/{studentId}")
    public StudentResponse update(@PathVariable UUID studentId, @Valid @RequestBody UpdateStudentRequest request, Authentication authentication) {
        return StudentResponse.from(studentService.update(authentication.getName(), studentId, request.name(), request.contactNumber(), request.notes()));
    }

    @PatchMapping("/{studentId}/status")
    public StudentResponse changeStatus(@PathVariable UUID studentId, @Valid @RequestBody ChangeStudentStatusRequest request, Authentication authentication) {
        return StudentResponse.from(studentService.changeStatus(authentication.getName(), studentId, request.status()));
    }
}
