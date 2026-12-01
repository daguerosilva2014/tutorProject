package com.academia.controller;

import com.academia.repository.AuditEntryRepository;
import com.academia.model.UserRole;
import com.academia.model.StudentStatus;
import com.academia.service.StudentService;
import com.academia.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditHistoryApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserService users;
    @Autowired AuditEntryRepository entries;
    @Autowired StudentService students;
    @Autowired TransactionTemplate transactions;

    private final String suffix = UUID.randomUUID().toString().substring(0, 8);

    @BeforeEach
    void setup() {
        users.create("Admin", "audit.admin." + suffix, "Password123!", UserRole.ADMIN);
        users.create("Teacher", "audit.teacher." + suffix, "Password123!", UserRole.TEACHER);
    }

    @Test
    void recordsActorAndOldNewValuesAndRestrictsAuditToAdmin() throws Exception {
        String admin = token("audit.admin." + suffix);
        String teacher = token("audit.teacher." + suffix);
        String studentId = createStudent(teacher);
        mvc.perform(patch("/api/v1/students/{id}/status", studentId)
                .header("Authorization", "Bearer " + teacher)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/audit-entries?entityType=STUDENT&entityId=" + studentId)
                .header("Authorization", "Bearer " + teacher)).andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/audit-entries?entityType=STUDENT&entityId=" + studentId + "&size=1")
                .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].actorName").value("audit.teacher." + suffix))
                .andExpect(jsonPath("$.items[0].before.status").value("ACTIVE"))
                .andExpect(jsonPath("$.items[0].after.status").value("INACTIVE"));

        String teacherId = users.findByUsername("audit.teacher." + suffix).id().toString();
        mvc.perform(get("/api/v1/audit-entries?entityType=STUDENT&userId=" + teacherId + "&page=1&size=1")
                .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].operation").value("CREATE"));

        mvc.perform(get("/api/v1/audit-entries?size=0")
                .header("Authorization", "Bearer " + admin)).andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/students/{id}/history", studentId)
                .header("Authorization", "Bearer " + teacher))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void failedOperationCreatesNoAuditEntry() throws Exception {
        String teacher = token("audit.teacher." + suffix);
        String studentId = createStudent(teacher);
        long before = entries.count();
        mvc.perform(patch("/api/v1/students/{id}/status", studentId)
                .header("Authorization", "Bearer " + teacher)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INVALID\"}"))
                .andExpect(status().isBadRequest());
        assertThat(entries.count()).isEqualTo(before);
    }

    @Test
    void historyKeepsPaymentsForInactiveStudentAndPaginates() throws Exception {
        String teacher = token("audit.teacher." + suffix);
        String studentId = createStudent(teacher);
        String packageResponse = mvc.perform(post("/api/v1/students/{id}/packages", studentId)
                .header("Authorization", "Bearer " + teacher)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"totalClasses\":2,\"price\":1000,\"purchasedAt\":\"2026-11-24\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String packageId = mapper.readTree(packageResponse).get("id").asText();
        mvc.perform(post("/api/v1/packages/{id}/payments", packageId)
                .header("Authorization", "Bearer " + teacher)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":500,\"paidAt\":\"2026-11-24\",\"method\":\"CASH\"}"))
                .andExpect(status().isCreated());
        mvc.perform(patch("/api/v1/students/{id}/status", studentId)
                .header("Authorization", "Bearer " + teacher)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/students/{id}/history?type=PACKAGE_PAYMENT&size=1", studentId)
                .header("Authorization", "Bearer " + teacher))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].type").value("PACKAGE_PAYMENT"));
    }

    @Test
    void auditRollsBackWithBusinessChange() {
        var student = students.create("Rollback student", null, null);
        long before = entries.count();
        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
            students.changeStatus(student.id(), StudentStatus.INACTIVE);
            throw new IllegalStateException("simulated failure after audit");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(students.findById(student.id()).status()).isEqualTo(StudentStatus.ACTIVE);
        assertThat(entries.count()).isEqualTo(before);
    }

    @Test
    void recordsRedactedContactChangeWithoutStoringTheContact() throws Exception {
        String teacher = token("audit.teacher." + suffix);
        String admin = token("audit.admin." + suffix);
        String studentId = createStudent(teacher);
        mvc.perform(patch("/api/v1/students/{id}", studentId)
                .header("Authorization", "Bearer " + teacher)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Audit student\",\"contactNumber\":\"123456\"}"))
                .andExpect(status().isOk());
        String response = mvc.perform(get("/api/v1/audit-entries?entityType=STUDENT&entityId=" + studentId)
                .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].after.redactedFieldsChanged[0]").value("contactNumber"))
                .andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("123456");
    }

    private String createStudent(String token) throws Exception {
        String response = mvc.perform(post("/api/v1/students")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Audit student\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("id").asText();
    }

    private String token(String username) throws Exception {
        String response = mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(java.util.Map.of("username", username, "password", "Password123!"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode body = mapper.readTree(response);
        return body.get("accessToken").asText();
    }
}
