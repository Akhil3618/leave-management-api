package com.akhil.leavemanagement.leave;

import java.time.Instant;
import java.time.LocalDate;

public record LeaveRequestResponse(
        Long id,
        Long employeeId,
        String employeeName,
        LocalDate startDate,
        LocalDate endDate,
        int days,
        LeaveType type,
        String reason,
        LeaveStatus status,
        Instant createdAt) {

    public static LeaveRequestResponse from(LeaveRequest request) {
        return new LeaveRequestResponse(
                request.getId(),
                request.getEmployee().getId(),
                request.getEmployee().getName(),
                request.getStartDate(),
                request.getEndDate(),
                request.numberOfDays(),
                request.getType(),
                request.getReason(),
                request.getStatus(),
                request.getCreatedAt());
    }
}
