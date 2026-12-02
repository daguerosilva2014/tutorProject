package com.academia.service;

import com.academia.exception.InvalidPasswordException;
import com.academia.exception.UserNotFoundException;
import com.academia.exception.UsernameAlreadyExistsException;
import com.academia.model.UserStatus;
import com.academia.model.UserRole;
import com.academia.model.User;
import com.academia.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder, AuditService audit) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional
    public User create(String name, String username, String rawPassword, UserRole role) {
        return create(null, name, username, rawPassword, role);
    }

    @Transactional
    public User create(String actorUsername, String name, String username, String rawPassword, UserRole role) {
        if (repository.existsByUsernameIgnoreCase(username)) {
            throw new UsernameAlreadyExistsException();
        }
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new InvalidPasswordException();
        }

        User newUser = User.create(name, username, passwordEncoder.encode(rawPassword), role);
        User saved = repository.save(newUser);
        audit.record(actorUsername, null, "USER", saved.id(), "CREATE", null, AuditValues.user(saved));
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<User> findAll(UserRole role, UserStatus status, int page, int size) {
        return repository.search(role, status, PageRequests.of(page, size, Sort.by("name", "id")));
    }

    @Transactional(readOnly = true)
    public User findById(UUID id) {
        return repository.findById(id).orElseThrow(UserNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return repository.findByUsernameIgnoreCase(username).orElseThrow(UserNotFoundException::new);
    }

    @Transactional
    public User update(UUID id, String name, UserRole role, boolean isActive) {
        return update(null, id, name, role, isActive);
    }

    @Transactional
    public User update(String actorUsername, UUID id, String name, UserRole role, boolean isActive) {
        User user = findById(id);
        var before = AuditValues.user(user);
        user.update(name, role, isActive ? UserStatus.ACTIVE : UserStatus.INACTIVE);
        audit.record(actorUsername, null, "USER", id, "UPDATE", before, AuditValues.user(user));
        return repository.save(user);
    }

    @Transactional(readOnly = true)
    public boolean hasAdmin() {
        return repository.existsByRole(UserRole.ADMIN);
    }

}
