package com.academia.service;

import com.academia.exception.InvalidPaymentException;
import com.academia.exception.PaymentExceedsBalanceException;
import com.academia.model.ClassPackage;
import com.academia.model.Money;
import com.academia.model.Payment;
import com.academia.model.PaymentMethod;
import com.academia.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {
    private final PaymentRepository repository;
    private final ClassPackageService packageService;
    private final UserService userService;
    private final AuditService audit;

    public PaymentService(PaymentRepository repository, ClassPackageService packageService, UserService userService, AuditService audit) {
        this.repository = repository;
        this.packageService = packageService;
        this.userService = userService;
        this.audit = audit;
    }

    @Transactional
    public Payment create(String username, UUID packageId, Money amount, LocalDate paidAt,
                          PaymentMethod method, String notes) {
        ClassPackage classPackage = packageService.findById(packageId);
        if (amount.amount().signum() <= 0) {
            throw new InvalidPaymentException();
        }
        if (amount.compareTo(classPackage.outstandingAmount()) > 0) {
            throw new PaymentExceedsBalanceException();
        }
        var beforePackage = AuditValues.classPackage(classPackage);
        classPackage.registerPayment(amount);
        Payment payment = repository.save(Payment.create(classPackage, amount, paidAt, method, notes,
                userService.findByUsername(username)));
        UUID studentId = classPackage.student().id();
        audit.record(username, studentId, "PAYMENT", payment.id(), "CREATE", null, AuditValues.payment(payment));
        audit.record(username, studentId, "PACKAGE", classPackage.id(), "PAYMENT_APPLIED", beforePackage, AuditValues.classPackage(classPackage));
        return payment;
    }

    @Transactional(readOnly = true)
    public List<Payment> findAll(UUID packageId) {
        packageService.findById(packageId);
        return repository.findByClassPackageIdOrderByPaidAtAscIdAsc(packageId);
    }
}
