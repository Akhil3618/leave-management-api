package com.akhil.leavemanagement.employee;

import com.akhil.leavemanagement.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, length = 60)
    private String department;

    @Column(nullable = false)
    private int leaveBalance;

    protected Employee() {
        // required by JPA
    }

    public Employee(String name, String email, String department, int leaveBalance) {
        this.name = name;
        this.email = email;
        this.department = department;
        this.leaveBalance = leaveBalance;
    }

    public void deductLeave(int days) {
        if (days > leaveBalance) {
            throw new BusinessRuleException(
                    "Employee " + id + " has " + leaveBalance + " leave days left but " + days + " were requested");
        }
        leaveBalance -= days;
    }

    public void updateDetails(String name, String email, String department) {
        this.name = name;
        this.email = email;
        this.department = department;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getDepartment() {
        return department;
    }

    public int getLeaveBalance() {
        return leaveBalance;
    }
}
