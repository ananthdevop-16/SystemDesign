package com.TaskManagement.TaskManager.DTO;

import java.time.LocalDateTime;

public record EmailJobResponseDTO(

        Long id,

        Integer taskId,

        String recipientEmail,

        String subject,

        String status,

        int attempts,

        LocalDateTime nextAttemptAt,

        String lastError,

        LocalDateTime createdAt

) {
}