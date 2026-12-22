package com.TaskManagement.TaskManager.Service;


import com.TaskManagement.TaskManager.DTO.TaskRequestDTO;


import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class IdempotencyService {

    private final IdempotencyTransactionService transactionService;
    private final ObjectMapper objectMapper;

    public IdempotencyService(
            IdempotencyTransactionService transactionService,
            ObjectMapper objectMapper
    ) {
        this.transactionService = transactionService;
        this.objectMapper = objectMapper;
    }

    public String createTask(
            TaskRequestDTO request,
            Integer currentUserId,
            String idempotencyKey
    ) {

        String validatedKey = validateKey(idempotencyKey);

        String requestHash = generateHash(request);

        for (int attempt = 1; attempt <= 3; attempt++) {

            try {

                return transactionService.execute(
                        request,
                        currentUserId,
                        validatedKey,
                        requestHash
                );

            } catch (//Duplicate (idempotent key..when tries to insert same task for multpile times)unique key or another database constraint violation
                    DataIntegrityViolationException |
                    PessimisticLockingFailureException e
            ) {

                // Retry using a fresh transaction
                if (attempt == 3) {
                    throw e;
                }
            }
        }

        throw new IllegalStateException(
                "Unable to process idempotent request"
        );
    }

    private String validateKey(String key) {

        try {

            UUID uuid = UUID.fromString(key);

            if (!uuid.toString().equalsIgnoreCase(key)) {
                throw new IllegalArgumentException();
            }

            return uuid.toString();

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must be a valid UUID"
            );
        }
    }

    private String generateHash(TaskRequestDTO request) {

        try {

            byte[] requestBytes =
                    objectMapper.writeValueAsBytes(request);

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(requestBytes);

            return HexFormat.of().formatHex(hash);

        } catch (
                tools.jackson.core.JacksonException |
                NoSuchAlgorithmException e
        ) {

            throw new IllegalStateException(
                    "Unable to generate request hash",
                    e
            );
        }
    }
}