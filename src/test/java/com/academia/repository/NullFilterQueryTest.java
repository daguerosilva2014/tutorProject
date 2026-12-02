package com.academia.repository;

import com.academia.model.Student;
import com.academia.model.Subject;
import com.academia.service.StudentService;
import com.academia.service.SubjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PostgreSQL rechaza parámetros nulos cuyo tipo no puede inferir ("could not determine data type of parameter").
 * Estas combinaciones no se ejercitan desde la API: el profesor siempre filtra por su propio id
 * y los listados autenticados de alumnos y materias siempre envían un estado.
 */
@SpringBootTest
@ActiveProfiles("test")
class NullFilterQueryTest {
    @Autowired AcademyClassRepository classRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired SubjectRepository subjectRepository;
    @Autowired StudentService studentService;
    @Autowired SubjectService subjectService;

    @Test
    void classSearchAcceptsAllFiltersNull() {
        assertDoesNotThrow(() -> classRepository.search(null, null, null, null, PageRequest.of(0, 1)));
    }

    @Test
    void studentAndSubjectSearchAcceptNullStatus() {
        Student student = studentService.create("Null Filter Student", null, null);
        Subject subject = subjectService.create("Null Filter Subject", null);

        assertTrue(studentRepository.search(null, "null filter student", PageRequest.of(0, 100)).stream()
                .anyMatch(found -> found.id().equals(student.id())));
        assertTrue(subjectRepository.search(null, "null filter subject", PageRequest.of(0, 100)).stream()
                .anyMatch(found -> found.id().equals(subject.id())));
    }
}
