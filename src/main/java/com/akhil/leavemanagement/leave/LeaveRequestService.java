package com.akhil.leavemanagement.leave;

import com.akhil.leavemanagement.employee.Employee;
import com.akhil.leavemanagement.employee.EmployeeRepository;
import com.akhil.leavemanagement.exception.BusinessRuleException;
import com.akhil.leavemanagement.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class LeaveRequestService {

    /** Requests that still block the dates they cover. */
    private static final Set<LeaveStatus> ACTIVE_STATUSES = EnumSet.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveRequestService(LeaveRequestRepository leaveRequestRepository, EmployeeRepository employeeRepository) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public LeaveRequestResponse apply(CreateLeaveRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.employeeId()));

        LeaveRequest leave = new LeaveRequest(employee, request.startDate(), request.endDate(),
                request.type(), request.reason());

        if (leave.numberOfDays() > employee.getLeaveBalance()) {
            throw new BusinessRuleException("Requested " + leave.numberOfDays() + " days but only "
                    + employee.getLeaveBalance() + " are available");
        }
        long overlapping = leaveRequestRepository.countOverlapping(
                employee.getId(), ACTIVE_STATUSES, request.startDate(), request.endDate());
        if (overlapping > 0) {
            throw new BusinessRuleException("These dates overlap with another pending or approved leave request");
        }
        return LeaveRequestResponse.from(leaveRequestRepository.save(leave));
    }

    public LeaveRequestResponse getById(Long id) {
        return LeaveRequestResponse.from(findLeave(id));
    }

    public List<LeaveRequestResponse> search(Long employeeId, LeaveStatus status) {
        return leaveRequestRepository.search(employeeId, status).stream()
                .map(LeaveRequestResponse::from)
                .toList();
    }

    /**
     * Approving deducts the days from the employee's balance. The balance is checked again
     * here because other requests may have been approved since this one was created.
     */
    @Transactional
    public LeaveRequestResponse approve(Long id) {
        LeaveRequest leave = findLeave(id);
        leave.approve();
        leave.getEmployee().deductLeave(leave.numberOfDays());
        return LeaveRequestResponse.from(leave);
    }

    @Transactional
    public LeaveRequestResponse reject(Long id) {
        LeaveRequest leave = findLeave(id);
        leave.reject();
        return LeaveRequestResponse.from(leave);
    }

    @Transactional
    public LeaveRequestResponse cancel(Long id) {
        LeaveRequest leave = findLeave(id);
        leave.cancel();
        return LeaveRequestResponse.from(leave);
    }

    private LeaveRequest findLeave(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request", id));
    }
}
