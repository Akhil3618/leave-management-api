package com.akhil.leavemanagement.leave;

import com.akhil.leavemanagement.employee.Employee;
import com.akhil.leavemanagement.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "leave_requests")
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveType type;

    @Column(length = 255)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected LeaveRequest() {
        // required by JPA
    }

    public LeaveRequest(Employee employee, LocalDate startDate, LocalDate endDate, LeaveType type, String reason) {
        this.employee = employee;
        this.startDate = startDate;
        this.endDate = endDate;
        this.type = type;
        this.reason = reason;
        this.status = LeaveStatus.PENDING;
        this.createdAt = Instant.now();
    }

    /**
     * Calendar days from start to end, both included.
     */
    public int numberOfDays() {
        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    public void approve() {
        requirePending("approve");
        status = LeaveStatus.APPROVED;
    }

    public void reject() {
        requirePending("reject");
        status = LeaveStatus.REJECTED;
    }

    public void cancel() {
        requirePending("cancel");
        status = LeaveStatus.CANCELLED;
    }

    private void requirePending(String action) {
        if (status != LeaveStatus.PENDING) {
            throw new BusinessRuleException("Cannot " + action + " leave request " + id + " because it is " + status);
        }
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public LeaveType getType() {
        return type;
    }

    public String getReason() {
        return reason;
    }

    public LeaveStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
