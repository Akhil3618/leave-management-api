package com.akhil.leavemanagement.employee;

import com.akhil.leavemanagement.exception.BusinessRuleException;
import com.akhil.leavemanagement.exception.ResourceNotFoundException;
import com.akhil.leavemanagement.leave.LeaveRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;

    public EmployeeService(EmployeeRepository employeeRepository, LeaveRequestRepository leaveRequestRepository) {
        this.employeeRepository = employeeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        if (employeeRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessRuleException("An employee with email " + request.email() + " already exists");
        }
        Employee employee = new Employee(request.name(), request.email(), request.department(),
                request.leaveBalanceOrDefault());
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    public EmployeeResponse getById(Long id) {
        return EmployeeResponse.from(findEmployee(id));
    }

    public Page<EmployeeResponse> list(String department, Pageable pageable) {
        Page<Employee> page = (department == null || department.isBlank())
                ? employeeRepository.findAll(pageable)
                : employeeRepository.findByDepartmentIgnoreCase(department, pageable);
        return page.map(EmployeeResponse::from);
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = findEmployee(id);
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new BusinessRuleException("An employee with email " + request.email() + " already exists");
        }
        employee.updateDetails(request.name(), request.email(), request.department());
        return EmployeeResponse.from(employee);
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = findEmployee(id);
        if (leaveRequestRepository.existsByEmployeeId(id)) {
            throw new BusinessRuleException("Employee " + id + " has leave history and cannot be deleted");
        }
        employeeRepository.delete(employee);
    }

    Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }
}
