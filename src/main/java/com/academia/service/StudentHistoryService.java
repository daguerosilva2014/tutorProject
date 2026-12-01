package com.academia.service;

import com.academia.dto.response.PageResponse;
import com.academia.dto.response.StudentHistoryItem;
import com.academia.model.ClassParticipation;
import com.academia.model.ClassStatus;
import com.academia.model.AttendanceStatus;
import com.academia.model.Payment;
import com.academia.model.PerClassPayment;
import com.academia.model.UserRole;
import com.academia.repository.ClassParticipationRepository;
import com.academia.repository.PaymentRepository;
import com.academia.repository.PerClassPaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class StudentHistoryService {
    private final StudentService students;
    private final ClassParticipationRepository participations;
    private final PaymentRepository payments;
    private final PerClassPaymentRepository perClassPayments;
    private final Clock clock;
    private final UserService users;

    public StudentHistoryService(StudentService students, ClassParticipationRepository participations,
                                 PaymentRepository payments, PerClassPaymentRepository perClassPayments,
                                 Clock clock, UserService users) {
        this.students = students;
        this.participations = participations;
        this.payments = payments;
        this.perClassPayments = perClassPayments;
        this.clock = clock;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentHistoryItem> find(String username, UUID studentId, Instant from, Instant to,
                                                  String type, int page, int size, String sort) {
        students.findById(studentId);
        var actor = users.findByUsername(username);
        if (page < 0 || size < 1 || size > 100 || (from != null && to != null && from.isAfter(to))
                || (!"asc".equalsIgnoreCase(sort) && !"desc".equalsIgnoreCase(sort))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid history filters");
        }
        List<StudentHistoryItem> items = new ArrayList<>();
        for (ClassParticipation participation : participations.findByStudentId(studentId)) {
            if (actor.role() == UserRole.TEACHER && !participation.academyClass().teacher().id().equals(actor.id())) continue;
            var academyClass = participation.academyClass();
            Instant classTime = academyClass.date().atTime(academyClass.startTime()).atZone(clock.getZone()).toInstant();
            items.add(new StudentHistoryItem("CLASS", classTime, participation.id(),
                    classTitle(academyClass.status()), "Modalidad: " + (participation.billingMode() == com.academia.model.BillingMode.PACKAGE ? "paquete" : "pago por clase")));
            if (participation.attendanceStatus() != AttendanceStatus.PENDING) {
                items.add(new StudentHistoryItem("ATTENDANCE",
                        participation.absenceNotifiedAt() == null ? classTime : participation.absenceNotifiedAt(),
                        participation.id(), attendanceTitle(participation.attendanceStatus()),
                        "Clase del " + academyClass.date()));
            }
            if (participation.recoveryTarget() != null) {
                items.add(new StudentHistoryItem("RECOVERY",
                        participation.recoveryTarget().academyClass().date().atTime(participation.recoveryTarget().academyClass().startTime()).atZone(clock.getZone()).toInstant(),
                        participation.id(), "Recuperación asignada",
                        "Clase destino: " + participation.recoveryTarget().academyClass().date()));
            }
        }
        for (Payment payment : payments.findByClassPackageStudentId(studentId)) {
            items.add(new StudentHistoryItem("PACKAGE_PAYMENT", start(payment.paidAt()), payment.id(),
                    "Pago de paquete", "$" + payment.amount().amount()));
        }
        for (PerClassPayment payment : perClassPayments.findByParticipationStudentId(studentId)) {
            if (actor.role() == UserRole.TEACHER && !payment.participation().academyClass().teacher().id().equals(actor.id())) continue;
            items.add(new StudentHistoryItem("PER_CLASS_PAYMENT", start(payment.paidAt()), payment.id(),
                    "Pago por clase", "$" + payment.amount().amount()));
        }
        Comparator<StudentHistoryItem> order = Comparator.comparing(StudentHistoryItem::occurredAt)
                .thenComparing(item -> item.entityId().toString()).thenComparing(StudentHistoryItem::type);
        if ("desc".equalsIgnoreCase(sort)) order = order.reversed();
        List<StudentHistoryItem> filtered = items.stream()
                .filter(item -> type == null || type.isBlank() || item.type().equalsIgnoreCase(type))
                .filter(item -> from == null || !item.occurredAt().isBefore(from))
                .filter(item -> to == null || !item.occurredAt().isAfter(to))
                .sorted(order).toList();
        long offset = (long) page * size;
        List<StudentHistoryItem> slice = offset >= filtered.size() ? List.of()
                : filtered.subList((int) offset, (int) Math.min(offset + size, filtered.size()));
        return new PageResponse<>(slice, page, size, filtered.size(), (int) ((filtered.size() + (long) size - 1) / size));
    }

    private Instant start(LocalDate date) {
        return date.atStartOfDay(clock.getZone()).toInstant();
    }

    private String classTitle(ClassStatus status) {
        return switch (status) {
            case SCHEDULED -> "Clase programada";
            case FINALIZED -> "Clase finalizada";
            case CANCELLED -> "Clase cancelada";
        };
    }

    private String attendanceTitle(AttendanceStatus status) {
        return switch (status) {
            case PRESENT -> "Presente";
            case ABSENT -> "Ausente";
            case JUSTIFIED_ABSENCE -> "Ausencia justificada";
            case PENDING -> "Pendiente";
        };
    }
}
