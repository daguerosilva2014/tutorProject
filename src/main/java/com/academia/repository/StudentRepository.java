package com.academia.repository;

import com.academia.model.Student;
import com.academia.model.StudentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {
    @Query("""
            select s from Student s
            where (:status is null or s.status = :status)
              and (:search = '' or lower(s.name) like lower(concat('%', :search, '%')))
            """)
    Page<Student> search(StudentStatus status, String search, Pageable pageable);
}
