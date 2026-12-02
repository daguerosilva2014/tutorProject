package com.academia.service;

import com.academia.exception.StudentNotFoundException;
import com.academia.model.Student;
import com.academia.model.StudentStatus;
import com.academia.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;

@Service
public class StudentService {
    private final StudentRepository repository;
    private final AuditService audit;

    public StudentService(StudentRepository repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    @Transactional
    public Student create(String name, String contactNumber, String notes) {
        return create(null, name, contactNumber, notes);
    }

    @Transactional
    public Student create(String username, String name, String contactNumber, String notes) {
        Student student = repository.save(Student.create(name, contactNumber, notes));
        audit.record(username, student.id(), "STUDENT", student.id(), "CREATE", null, AuditValues.student(student));
        return student;
    }

    @Transactional(readOnly = true)
    public Page<Student> findAll(StudentStatus status, String search, int page, int size) {
        String term = search == null || search.isBlank() ? "" : search.trim();
        return repository.search(status, term, PageRequests.of(page, size, Sort.by("name", "id")));
    }

    @Transactional(readOnly = true)
    public Student findById(UUID id) {
        return repository.findById(id).orElseThrow(StudentNotFoundException::new);
    }

    @Transactional
    public Student update(UUID id, String name, String contactNumber, String notes) {
        return update(null, id, name, contactNumber, notes);
    }

    @Transactional
    public Student update(String username, UUID id, String name, String contactNumber, String notes) {
        Student student = findById(id);
        var before = AuditValues.student(student);
        String oldContact = student.contactNumber();
        String oldNotes = student.notes();
        student.update(name, contactNumber, notes);
        List<String> redacted = new ArrayList<>();
        if (!Objects.equals(oldContact, student.contactNumber())) redacted.add("contactNumber");
        if (!Objects.equals(oldNotes, student.notes())) redacted.add("notes");
        audit.record(username, id, "STUDENT", id, "UPDATE", before,
                AuditValues.withRedactedChanges(AuditValues.student(student), redacted));
        return student;
    }

    @Transactional
    public Student changeStatus(UUID id, StudentStatus status) {
        return changeStatus(null, id, status);
    }

    @Transactional
    public Student changeStatus(String username, UUID id, StudentStatus status) {
        Student student = findById(id);
        var before = AuditValues.student(student);
        student.changeStatus(status);
        audit.record(username, id, "STUDENT", id, "STATUS_CHANGE", before, AuditValues.student(student));
        return student;
    }
}
