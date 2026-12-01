package com.academia.service;

import com.academia.model.AcademyClass;
import com.academia.model.ClassPackage;
import com.academia.model.ClassParticipation;
import com.academia.model.Payment;
import com.academia.model.PerClassPayment;
import com.academia.model.Student;
import com.academia.model.Subject;
import com.academia.model.User;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Only intentional business fields are persisted in audit entries. */
public final class AuditValues {
    private AuditValues() {}

    public static Map<String, Object> student(Student value) {
        return values("name", value.name(), "status", value.status());
    }

    public static Map<String, Object> subject(Subject value) {
        return values("name", value.name(), "status", value.status());
    }

    public static Map<String, Object> user(User value) {
        return values("name", value.name(), "username", value.username(), "role", value.role(), "status", value.status());
    }

    public static Map<String, Object> academyClass(AcademyClass value) {
        return values("teacherId", value.teacher().id(), "date", value.date(), "startTime", value.startTime(),
                "endTime", value.endTime(), "status", value.status());
    }

    public static Map<String, Object> participation(ClassParticipation value) {
        return values("classId", value.academyClass().id(), "studentId", value.student().id(),
                "subjectIds", value.subjects().stream().map(subject -> subject.id().toString()).sorted().toList(),
                "billingMode", value.billingMode(), "unitPrice", value.unitPrice() == null ? null : value.unitPrice().amount(),
                "attendanceStatus", value.attendanceStatus(), "consumptionStatus", value.consumptionStatus(),
                "consumedPackageId", value.consumedPackage() == null ? null : value.consumedPackage().id(),
                "paidAmount", value.paidAmount().amount(),
                "recoveryTargetId", value.recoveryTarget() == null ? null : value.recoveryTarget().id());
    }

    public static Map<String, Object> classPackage(ClassPackage value) {
        return values("studentId", value.student().id(), "totalClasses", value.totalClasses(),
                "usedClasses", value.usedClasses(), "price", value.price().amount(),
                "paidAmount", value.paidAmount().amount(), "purchasedAt", value.purchasedAt());
    }

    public static Map<String, Object> payment(Payment value) {
        return values("packageId", value.classPackage().id(), "amount", value.amount().amount(),
                "paidAt", value.paidAt(), "method", value.method());
    }

    public static Map<String, Object> perClassPayment(PerClassPayment value) {
        return values("participationId", value.participation().id(), "amount", value.amount().amount(),
                "paidAt", value.paidAt(), "method", value.method());
    }

    public static Map<String, Object> withRedactedChanges(Map<String, Object> values, List<String> fields) {
        if (fields.isEmpty()) return values;
        Map<String, Object> result = new LinkedHashMap<>(values);
        result.put("redactedFieldsChanged", fields);
        return result;
    }

    private static Map<String, Object> values(Object... pairs) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) values.put((String) pairs[index], pairs[index + 1]);
        return values;
    }
}
