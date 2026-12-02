package com.academia.service;

import com.academia.exception.SubjectNotFoundException;
import com.academia.model.Subject;
import com.academia.model.SubjectStatus;
import com.academia.repository.SubjectRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class SubjectService {
    private final SubjectRepository repository;
    private final AuditService audit;

    public SubjectService(SubjectRepository repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    @Transactional
    public Subject create(String name, String description) {
        return create(null, name, description);
    }

    @Transactional
    public Subject create(String username, String name, String description) {
        Subject subject = repository.save(Subject.create(name, description));
        audit.record(username, null, "SUBJECT", subject.id(), "CREATE", null, AuditValues.subject(subject));
        return subject;
    }

    @Transactional(readOnly = true)
    public Page<Subject> findAll(SubjectStatus status, String search, int page, int size) {
        String term = search == null || search.isBlank() ? "" : search.trim();
        return repository.search(status, term, PageRequests.of(page, size, Sort.by("name", "id")));
    }

    @Transactional(readOnly = true)
    public Subject findById(UUID id) {
        return repository.findById(id).orElseThrow(SubjectNotFoundException::new);
    }

    @Transactional
    public Subject update(UUID id, String name, String description) {
        return update(null, id, name, description);
    }

    @Transactional
    public Subject update(String username, UUID id, String name, String description) {
        Subject subject = findById(id);
        var before = AuditValues.subject(subject);
        String oldDescription = subject.description();
        subject.update(name, description);
        audit.record(username, null, "SUBJECT", id, "UPDATE", before,
                AuditValues.withRedactedChanges(AuditValues.subject(subject),
                        Objects.equals(oldDescription, subject.description()) ? List.of() : List.of("description")));
        return subject;
    }

    @Transactional
    public Subject changeStatus(UUID id, SubjectStatus status) {
        return changeStatus(null, id, status);
    }

    @Transactional
    public Subject changeStatus(String username, UUID id, SubjectStatus status) {
        Subject subject = findById(id);
        var before = AuditValues.subject(subject);
        subject.changeStatus(status);
        audit.record(username, null, "SUBJECT", id, "STATUS_CHANGE", before, AuditValues.subject(subject));
        return subject;
    }
}
