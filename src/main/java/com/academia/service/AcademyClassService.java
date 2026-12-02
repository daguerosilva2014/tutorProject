package com.academia.service;

import com.academia.exception.AcademyClassNotFoundException;
import com.academia.exception.ClassAccessDeniedException;
import com.academia.exception.InvalidClassScheduleException;
import com.academia.exception.InvalidClassStateException;
import com.academia.exception.InvalidTeacherException;
import com.academia.model.AcademyClass;
import com.academia.model.ClassStatus;
import com.academia.model.User;
import com.academia.model.UserRole;
import com.academia.model.UserStatus;
import com.academia.repository.AcademyClassRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class AcademyClassService {
    private final AcademyClassRepository repository;
    private final UserService userService;
    private final AuditService audit;

    public AcademyClassService(AcademyClassRepository repository, UserService userService, AuditService audit) {
        this.repository = repository;
        this.userService = userService;
        this.audit = audit;
    }

    @Transactional
    public AcademyClass create(String username, UUID teacherId, LocalDate date,
                               LocalTime startTime, LocalTime endTime, String notes) {
        User actor = userService.findByUsername(username);
        UUID assignedTeacherId = teacherId;
        if (actor.role() == UserRole.TEACHER) {
            if (teacherId != null && !teacherId.equals(actor.id())) {
                throw new ClassAccessDeniedException();
            }
            assignedTeacherId = actor.id();
        }
        if (assignedTeacherId == null) {
            throw new InvalidTeacherException();
        }
        User teacher = userService.findById(assignedTeacherId);
        if (teacher.role() != UserRole.TEACHER || teacher.status() != UserStatus.ACTIVE) {
            throw new InvalidTeacherException();
        }
        validateSchedule(date, startTime, endTime);
        AcademyClass academyClass = repository.save(AcademyClass.create(teacher, date, startTime, endTime, notes));
        audit.record(username, null, "CLASS", academyClass.id(), "CREATE", null, AuditValues.academyClass(academyClass));
        return academyClass;
    }

    @Transactional(readOnly = true)
    public Page<AcademyClass> findAll(String username, LocalDate fromDate, LocalDate toDate,
                                      UUID teacherId, ClassStatus status, int page, int size) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new InvalidClassScheduleException();
        }
        User actor = userService.findByUsername(username);
        if (actor.role() == UserRole.TEACHER) {
            if (teacherId != null && !teacherId.equals(actor.id())) {
                throw new ClassAccessDeniedException();
            }
            teacherId = actor.id();
        }
        // El orden (fecha, hora de inicio, id) está definido en la consulta.
        return repository.search(fromDate, toDate, teacherId, status, PageRequests.of(page, size, Sort.unsorted()));
    }

    @Transactional(readOnly = true)
    public AcademyClass findById(String username, UUID id) {
        AcademyClass academyClass = repository.findById(id).orElseThrow(AcademyClassNotFoundException::new);
        requireAccess(userService.findByUsername(username), academyClass);
        return academyClass;
    }

    @Transactional
    public AcademyClass update(String username, UUID id, LocalDate date,
                               LocalTime startTime, LocalTime endTime, String notes) {
        AcademyClass academyClass = findById(username, id);
        validateSchedule(date, startTime, endTime);
        if (academyClass.status() != ClassStatus.SCHEDULED) {
            throw new InvalidClassStateException();
        }
        var before = AuditValues.academyClass(academyClass);
        String oldNotes = academyClass.notes();
        academyClass.update(date, startTime, endTime, notes);
        audit.record(username, null, "CLASS", id, "UPDATE", before,
                AuditValues.withRedactedChanges(AuditValues.academyClass(academyClass),
                        Objects.equals(oldNotes, academyClass.notes()) ? List.of() : List.of("notes")));
        return academyClass;
    }

    @Transactional
    public AcademyClass cancel(String username, UUID id) {
        AcademyClass academyClass = findById(username, id);
        if (academyClass.status() != ClassStatus.SCHEDULED) {
            throw new InvalidClassStateException();
        }
        var before = AuditValues.academyClass(academyClass);
        academyClass.cancel();
        audit.record(username, null, "CLASS", id, "CANCEL", before, AuditValues.academyClass(academyClass));
        return academyClass;
    }

    private void requireAccess(User actor, AcademyClass academyClass) {
        if (actor.role() == UserRole.TEACHER && !actor.id().equals(academyClass.teacher().id())) {
            throw new ClassAccessDeniedException();
        }
    }

    private void validateSchedule(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (date == null || startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new InvalidClassScheduleException();
        }
    }
}
