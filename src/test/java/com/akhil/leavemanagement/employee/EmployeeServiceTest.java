package com.akhil.leavemanagement.employee;

import com.akhil.leavemanagement.exception.BusinessRuleException;
import com.akhil.leavemanagement.exception.ResourceNotFoundException;
import com.akhil.leavemanagement.leave.LeaveRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @InjectMocks
    private EmployeeService service;

    @Test
    void createUsesDefaultBalanceWhenNoneIsGiven() {
        when(employeeRepository.existsByEmailIgnoreCase("neha@example.com")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(call -> call.getArgument(0));

        service.create(new EmployeeRequest("Neha Gupta", "neha@example.com", "HR", null));

        ArgumentCaptor<Employee> saved = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(saved.capture());
        assertThat(saved.getValue().getLeaveBalance()).isEqualTo(EmployeeRequest.DEFAULT_LEAVE_BALANCE);
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(employeeRepository.existsByEmailIgnoreCase("neha@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new EmployeeRequest("Neha Gupta", "neha@example.com", "HR", 15)))
                .isInstanceOf(BusinessRuleException.class);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void getByIdThrowsWhenEmployeeDoesNotExist() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Employee with id 99 was not found");
    }

    @Test
    void updateKeepsTheLeaveBalance() {
        Employee existing = new Employee("Neha Gupta", "neha@example.com", "HR", 14);
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailIgnoreCaseAndIdNot("neha.g@example.com", 3L)).thenReturn(false);

        EmployeeResponse updated = service.update(3L,
                new EmployeeRequest("Neha Gupta", "neha.g@example.com", "Finance", 30));

        assertThat(updated.department()).isEqualTo("Finance");
        assertThat(updated.email()).isEqualTo("neha.g@example.com");
        assertThat(updated.leaveBalance()).isEqualTo(14);
    }

    @Test
    void deleteIsBlockedWhenEmployeeHasLeaveHistory() {
        Employee existing = new Employee("Neha Gupta", "neha@example.com", "HR", 14);
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(leaveRequestRepository.existsByEmployeeId(3L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(3L)).isInstanceOf(BusinessRuleException.class);
        verify(employeeRepository, never()).delete(any());
    }
}
