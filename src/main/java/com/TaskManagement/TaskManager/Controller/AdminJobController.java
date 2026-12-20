package com.TaskManagement.TaskManager.Controller;

import com.TaskManagement.TaskManager.DTO.EmailJobResponseDTO;
import com.TaskManagement.TaskManager.Service.EmailJobService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/jobs")
public class AdminJobController {

    private final EmailJobService emailJobService;

    public AdminJobController(
            EmailJobService emailJobService
    ) {

        this.emailJobService = emailJobService;
    }

    @GetMapping
    public ResponseEntity<List<EmailJobResponseDTO>>
    getJobs(

            @RequestParam(
                    name = "status",
                    defaultValue = "DEAD"
            )
            String status
    ) {

        return ResponseEntity.ok(
                emailJobService.getJobsByStatus(status)
        );
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<EmailJobResponseDTO>
    retryJob(

            @PathVariable("id") Long id
    ) {

        return ResponseEntity.accepted()
                .body(emailJobService.retryJob(id));
    }
}