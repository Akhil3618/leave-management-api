package com.akhil.leavemanagement.leave;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    boolean existsByEmployeeId(Long employeeId);

    /**
     * Both filters are optional. The employee is fetched in the same query to avoid one
     * extra select per row (the N+1 problem) when the response includes the employee name.
     */
    @Query("""
            select l from LeaveRequest l join fetch l.employee e
            where (:employeeId is null or e.id = :employeeId)
              and (:status is null or l.status = :status)
            order by l.startDate desc
            """)
    List<LeaveRequest> search(@Param("employeeId") Long employeeId, @Param("status") LeaveStatus status);

    /**
     * Two date ranges overlap when each one starts on or before the other one ends.
     */
    @Query("""
            select count(l) from LeaveRequest l
            where l.employee.id = :employeeId
              and l.status in :statuses
              and l.startDate <= :endDate
              and l.endDate >= :startDate
            """)
    long countOverlapping(@Param("employeeId") Long employeeId,
                          @Param("statuses") Collection<LeaveStatus> statuses,
                          @Param("startDate") LocalDate startDate,
                          @Param("endDate") LocalDate endDate);
}
