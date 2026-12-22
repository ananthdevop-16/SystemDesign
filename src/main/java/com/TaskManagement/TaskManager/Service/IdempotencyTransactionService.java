package com.TaskManagement.TaskManager.Service;

import com.TaskManagement.TaskManager.DTO.TaskRequestDTO;
import com.TaskManagement.TaskManager.DTO.TaskResponseDTO;
import com.TaskManagement.TaskManager.Exceptions.IdempotencyConflictException;
import com.TaskManagement.TaskManager.Model.IdempotencyRecord;
import com.TaskManagement.TaskManager.Repository.IdempotencyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.JacksonException;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class IdempotencyTransactionService {

    private final IdempotencyRepository idempotencyRepository;
    private final TaskService taskService;
    private final tools.jackson.databind.ObjectMapper objectMapper;

    public IdempotencyTransactionService(
            IdempotencyRepository idempotencyRepository,
            TaskService taskService,
            ObjectMapper objectMapper
    ) {
        this.idempotencyRepository = idempotencyRepository;
        this.taskService = taskService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public String execute(
            TaskRequestDTO request,
            Integer currentUserId,
            String key,
            String requestHash
    ) {

        Optional<IdempotencyRecord> existingRecord =
                idempotencyRepository.findForUpdate(
                        currentUserId,
                        key
                );

        if (existingRecord.isPresent()) {

            IdempotencyRecord existing = existingRecord.get();

            // Check whether the key has expired
            if (!existing.getExpiresAt()
                    .isAfter(LocalDateTime.now())) {

                idempotencyRepository.delete(existing);
                idempotencyRepository.flush();

            } else {

                // Same key with a different request body
                if (!existing.getRequestHash()
                        .equals(requestHash)) {

                    throw new IdempotencyConflictException(
                            "Idempotency key already used "
                                    + "with a different request body"
                    );
                }

                // Replay the original response
                return existing.getResponseBody();
            }
        }

        // Reserve the idempotency key
        IdempotencyRecord record = new IdempotencyRecord();

        record.setUserId(currentUserId);
        record.setIdempotencyKey(key);
        record.setRequestHash(requestHash);

        idempotencyRepository.saveAndFlush(record);

        // Reuse existing task creation logic
        TaskResponseDTO createdTask =
                taskService.createTask(
                        request,
                        currentUserId
                );

        // Store original response
        String responseBody = serializeResponse(createdTask);

        record.setTaskId(createdTask.getTaskId());
        record.setResponseBody(responseBody);

        idempotencyRepository.save(record);

        return responseBody;
    }

    private String serializeResponse(TaskResponseDTO response) {

        //responsible for converting object into json string. It uses the Jackson library's ObjectMapper to perform the serialization
        //String responseBody = "{\"taskId\":101,\"title\":\"Learn Spring Boot\",...}";
        try {
            return objectMapper.writeValueAsString(response);

        } catch (tools.jackson.core.JacksonException e) {

            throw new IllegalStateException(
                    "Unable to serialize task response",
                    e
            );
        }
    }
}