package com.akhil.leavemanagement.leave;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/leave-requests")
@Tag(name = "Leave requests", description = "Apply for leave and approve, reject or cancel requests")
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    public LeaveRequestController(LeaveRequestService leaveRequestService) {
        this.leaveRequestService = leaveRequestService;
    }

    @PostMapping
    @Operation(summary = "Apply for leave")
    public ResponseEntity<LeaveRequestResponse> apply(@Valid @RequestBody CreateLeaveRequest request) {
        LeaveRequestResponse created = leaveRequestService.apply(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one leave request")
    public LeaveRequestResponse getById(@PathVariable Long id) {
        return leaveRequestService.getById(id);
    }

    @GetMapping
    @Operation(summary = "List leave requests, optionally filtered by employee and status")
    public List<LeaveRequestResponse> search(@RequestParam(required = false) Long employeeId,
                                             @RequestParam(required = false) LeaveStatus status) {
        return leaveRequestService.search(employeeId, status);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a pending request and deduct the days from the balance")
    public LeaveRequestResponse approve(@PathVariable Long id) {
        return leaveRequestService.approve(id);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a pending request")
    public LeaveRequestResponse reject(@PathVariable Long id) {
        return leaveRequestService.reject(id);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending request")
    public LeaveRequestResponse cancel(@PathVariable Long id) {
        return leaveRequestService.cancel(id);
    }
}
