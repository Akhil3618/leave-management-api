package com.akhil.leavemanagement.employee;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body for creating or updating an employee.
 * The leave balance is only used on create; updates keep the current balance.
 */
public record EmployeeRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 60) String department,
        @Min(0) @Max(60) Integer leaveBalance) {

    static final int DEFAULT_LEAVE_BALANCE = 20;

    int leaveBalanceOrDefault() {
        return leaveBalance == null ? DEFAULT_LEAVE_BALANCE : leaveBalance;
    }
}
