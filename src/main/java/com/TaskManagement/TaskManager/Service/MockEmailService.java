package com.TaskManagement.TaskManager.Service;


import com.TaskManagement.TaskManager.DTO.EmailRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MockEmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(MockEmailService.class);

    @Value("${mock.failure-rate:0.3}")
    private double failureRate;

    @Value("${mock.delay-ms:3000}")
    private long delayMs;

    private final Set<String> processedKeys =
            ConcurrentHashMap.newKeySet();

    public boolean sendEmail(
            String idempotencyKey,
            EmailRequest request
    ) throws InterruptedException {

        // Check whether this email was already sent
        if (processedKeys.contains(idempotencyKey)) {

            logger.info(
                    "Duplicate email ignored. Key: {}",
                    idempotencyKey
            );

            return true;
        }

        // Simulate provider delay
        Thread.sleep(delayMs);

        // Simulate random provider failure
        if (ThreadLocalRandom.current().nextDouble()
                < failureRate) {

            logger.warn(
                    "Mock email provider failed. Key: {}",
                    idempotencyKey
            );

            return false;
        }

        // Atomically register the successful email
        if (processedKeys.add(idempotencyKey)) {

            logger.info(
                    "EMAIL SENT | Key: {} | To: {} | Subject: {}",
                    idempotencyKey,
                    request.to(),
                    request.subject()
            );

        } else {

            logger.info(
                    "Duplicate email ignored. Key: {}",
                    idempotencyKey
            );
        }

        return true;
    }
}