package com.akhil.leavemanagement.leave;

import com.akhil.leavemanagement.employee.Employee;
import com.akhil.leavemanagement.employee.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class LeaveRequestRepositoryTest {

    private static final Set<LeaveStatus> ACTIVE = EnumSet.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);
    private static final LocalDate MAR_10 = LocalDate.of(2030, 3, 10);

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private Employee aman;
    private Employee riya;

    @BeforeEach
    void setUp() {
        aman = employeeRepository.save(new Employee("Aman", "aman.repo@example.com", "Engineering", 20));
        riya = employeeRepository.save(new Employee("Riya", "riya.repo@example.com", "Engineering", 20));
        // Aman is on leave from 10 to 12 March.
        leaveRequestRepository.save(new LeaveRequest(aman, MAR_10, MAR_10.plusDays(2), LeaveType.CASUAL, null));
    }

    @Test
    void detectsOverlappingDates() {
        assertThat(countOverlapping(aman, MAR_10.plusDays(2), MAR_10.plusDays(4))).isEqualTo(1);
        assertThat(countOverlapping(aman, MAR_10.minusDays(5), MAR_10)).isEqualTo(1);
        assertThat(countOverlapping(aman, MAR_10.minusDays(1), MAR_10.plusDays(5))).isEqualTo(1);
    }

    @Test
    void ignoresAdjacentDatesAndOtherEmployees() {
        assertThat(countOverlapping(aman, MAR_10.plusDays(3), MAR_10.plusDays(4))).isZero();
        assertThat(countOverlapping(riya, MAR_10, MAR_10.plusDays(2))).isZero();
    }

    @Test
    void cancelledRequestsDoNotBlockDates() {
        LeaveRequest cancelled = new LeaveRequest(riya, MAR_10, MAR_10, LeaveType.SICK, null);
        cancelled.cancel();
        leaveRequestRepository.save(cancelled);

        assertThat(countOverlapping(riya, MAR_10, MAR_10)).isZero();
    }

    @Test
    void searchFiltersByEmployeeAndStatus() {
        LeaveRequest riyasLeave = new LeaveRequest(riya, MAR_10, MAR_10, LeaveType.SICK, null);
        riyasLeave.approve();
        leaveRequestRepository.save(riyasLeave);

        assertThat(leaveRequestRepository.search(riya.getId(), null)).hasSize(1);
        assertThat(leaveRequestRepository.search(null, LeaveStatus.APPROVED))
                .extracting(leave -> leave.getEmployee().getName())
                .containsExactly("Riya");
        assertThat(leaveRequestRepository.search(aman.getId(), LeaveStatus.APPROVED)).isEmpty();
    }

    private long countOverlapping(Employee employee, LocalDate start, LocalDate end) {
        return leaveRequestRepository.countOverlapping(employee.getId(), ACTIVE, start, end);
    }
}
