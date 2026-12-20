package com.TaskManagement.TaskManager.Controller;

import com.TaskManagement.TaskManager.DTO.EmailRequest;
import com.TaskManagement.TaskManager.Service.MockEmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/mock")
public class MockEmailController {

    private final MockEmailService mockEmailService;

    public MockEmailController(
            MockEmailService mockEmailService
    ) {
        this.mockEmailService = mockEmailService;
    }

    @PostMapping("/email")
    public ResponseEntity<Map<String, String>> sendEmail(

            @RequestHeader("Idempotency-Key")
            String idempotencyKey,

            @RequestBody EmailRequest request
    ) {

        if (idempotencyKey.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Idempotency key is required")
            );
        }

        try {

            boolean success = mockEmailService.sendEmail(
                    idempotencyKey,
                    request
            );

            if (success) {

                return ResponseEntity.ok(
                        Map.of("message", "Email processed successfully")
                );
            }

            return ResponseEntity.status(500).body(
                    Map.of("error", "Mock email provider failed")
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return ResponseEntity.status(503).body(
                    Map.of("error", "Email processing interrupted")
            );
        }
    }
}