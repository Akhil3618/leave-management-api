package com.akhil.leavemanagement.employee;

public record EmployeeResponse(Long id, String name, String email, String department, int leaveBalance) {

    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getLeaveBalance());
    }
}
