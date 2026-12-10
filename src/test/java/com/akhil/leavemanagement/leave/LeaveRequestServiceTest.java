package com.akhil.leavemanagement.leave;

import com.akhil.leavemanagement.employee.Employee;
import com.akhil.leavemanagement.employee.EmployeeRepository;
import com.akhil.leavemanagement.exception.BusinessRuleException;
import com.akhil.leavemanagement.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaveRequestServiceTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private LeaveRequestService service;

    private final LocalDate start = LocalDate.now().plusDays(7);
    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = new Employee("Aman Verma", "aman@example.com", "Engineering", 10);
    }

    @Test
    void applyCreatesPendingRequest() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.countOverlapping(any(), any(), any(), any())).thenReturn(0L);
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(call -> call.getArgument(0));

        LeaveRequestResponse response = service.apply(
                new CreateLeaveRequest(1L, start, start.plusDays(2), LeaveType.CASUAL, "Family function"));

        assertThat(response.status()).isEqualTo(LeaveStatus.PENDING);
        assertThat(response.days()).isEqualTo(3);
        assertThat(response.employeeName()).isEqualTo("Aman Verma");
    }

    @Test
    void applyFailsWhenBalanceIsTooLow() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> service.apply(
                new CreateLeaveRequest(1L, start, start.plusDays(10), LeaveType.EARNED, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("only 10 are available");
        verify(leaveRequestRepository, never()).save(any());
    }

    @Test
    void applyFailsWhenDatesOverlapAnotherRequest() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.countOverlapping(any(), any(), any(), any())).thenReturn(1L);

        assertThatThrownBy(() -> service.apply(
                new CreateLeaveRequest(1L, start, start, LeaveType.SICK, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("overlap");
        verify(leaveRequestRepository, never()).save(any());
    }

    @Test
    void applyFailsForUnknownEmployee() {
        when(employeeRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.apply(
                new CreateLeaveRequest(42L, start, start, LeaveType.CASUAL, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void approveDeductsDaysFromBalance() {
        LeaveRequest leave = new LeaveRequest(employee, start, start.plusDays(3), LeaveType.CASUAL, null);
        when(leaveRequestRepository.findById(5L)).thenReturn(Optional.of(leave));

        LeaveRequestResponse response = service.approve(5L);

        assertThat(response.status()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(employee.getLeaveBalance()).isEqualTo(6);
    }

    @Test
    void approveFailsIfBalanceIsNoLongerEnough() {
        Employee lowBalance = new Employee("Riya Sharma", "riya@example.com", "Engineering", 2);
        LeaveRequest leave = new LeaveRequest(lowBalance, start, start.plusDays(2), LeaveType.CASUAL, null);
        when(leaveRequestRepository.findById(5L)).thenReturn(Optional.of(leave));

        assertThatThrownBy(() -> service.approve(5L)).isInstanceOf(BusinessRuleException.class);
        assertThat(lowBalance.getLeaveBalance()).isEqualTo(2);
    }

    @Test
    void onlyPendingRequestsCanBeApproved() {
        LeaveRequest leave = new LeaveRequest(employee, start, start, LeaveType.CASUAL, null);
        leave.reject();
        when(leaveRequestRepository.findById(5L)).thenReturn(Optional.of(leave));

        assertThatThrownBy(() -> service.approve(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("REJECTED");
    }

    @Test
    void cancelMarksPendingRequestCancelled() {
        LeaveRequest leave = new LeaveRequest(employee, start, start, LeaveType.CASUAL, null);
        when(leaveRequestRepository.findById(5L)).thenReturn(Optional.of(leave));

        assertThat(service.cancel(5L).status()).isEqualTo(LeaveStatus.CANCELLED);
        assertThat(employee.getLeaveBalance()).isEqualTo(10);
    }
}
