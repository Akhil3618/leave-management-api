package com.akhil.leavemanagement;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the whole application against the in memory H2 database and calls the API over MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LeaveFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void applyApproveAndCheckBalance() throws Exception {
        long employeeId = createEmployee("flow.user@example.com", 10);
        LocalDate start = LocalDate.now().plusDays(10);

        String leaveJson = mockMvc.perform(post("/api/leave-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(leaveBody(employeeId, start, start.plusDays(2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.days").value(3))
                .andReturn().getResponse().getContentAsString();
        long leaveId = ((Number) JsonPath.read(leaveJson, "$.id")).longValue();

        mockMvc.perform(post("/api/leave-requests/{id}/approve", leaveId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/employees/{id}", employeeId))
                .andExpect(jsonPath("$.leaveBalance").value(7));

        // Same dates again: blocked because they overlap the approved request.
        mockMvc.perform(post("/api/leave-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(leaveBody(employeeId, start.plusDays(1), start.plusDays(1))))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/leave-requests").param("employeeId", String.valueOf(employeeId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Approving twice is not allowed.
        mockMvc.perform(post("/api/leave-requests/{id}/approve", leaveId))
                .andExpect(status().isConflict());
    }

    @Test
    void endDateBeforeStartDateIsRejected() throws Exception {
        long employeeId = createEmployee("dates.user@example.com", 10);
        LocalDate start = LocalDate.now().plusDays(5);

        mockMvc.perform(post("/api/leave-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(leaveBody(employeeId, start, start.minusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dateRangeValid").value("endDate must be on or after startDate"));
    }

    @Test
    void sampleEmployeesAreLoadedAndCanBeFilteredByDepartment() throws Exception {
        mockMvc.perform(get("/api/employees").param("department", "finance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[0].department").value("Finance"));
    }

    @Test
    void openApiDocsAreServed() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Leave Management API"));
    }

    private long createEmployee(String email, int leaveBalance) throws Exception {
        String json = mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Test User", "email": "%s", "department": "QA", "leaveBalance": %d}
                                """.formatted(email, leaveBalance)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static String leaveBody(long employeeId, LocalDate start, LocalDate end) {
        return """
                {"employeeId": %d, "startDate": "%s", "endDate": "%s", "type": "CASUAL", "reason": "Personal work"}
                """.formatted(employeeId, start, end);
    }
}
