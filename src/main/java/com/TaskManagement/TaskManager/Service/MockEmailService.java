package com.TaskManagement.TaskManager.Service;

import com.TaskManagement.TaskManager.DTO.EmailRequest;
import com.TaskManagement.TaskManager.Model.ProcessedEmail;
import com.TaskManagement.TaskManager.Repository.ProcessedEmailRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class MockEmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(MockEmailService.class);

    private final ProcessedEmailRepository
            processedEmailRepository;

    @Value("${mock.failure-rate:0.3}")
    private double failureRate;

    @Value("${mock.delay-ms:3000}")
    private long delayMs;

    public MockEmailService(
            ProcessedEmailRepository processedEmailRepository
    ) {

        this.processedEmailRepository =
                processedEmailRepository;
    }

    public synchronized boolean sendEmail(
            String idempotencyKey,
            EmailRequest request
    ) throws InterruptedException {

        // Check whether email was already processed
        if (processedEmailRepository.existsById(
                idempotencyKey
        )) {

            logger.info(
                    "Duplicate email ignored. Key: {}",
                    idempotencyKey
            );

            return true;
        }

        // Simulate provider delay
        Thread.sleep(delayMs);

        // Simulate provider failure
        if (ThreadLocalRandom.current().nextDouble()
                < failureRate) {

            logger.warn(
                    "Mock email provider failed. Key: {}",
                    idempotencyKey
            );

            return false;
        }

        // Store successful simulated delivery
        ProcessedEmail processedEmail =
                new ProcessedEmail();

        processedEmail.setIdempotencyKey(
                idempotencyKey
        );

        processedEmail.setRecipientEmail(
                request.to()
        );

        processedEmail.setSubject(
                request.subject()
        );

        processedEmailRepository.saveAndFlush(
                processedEmail
        );

        logger.info(
                "EMAIL SENT | Key: {} | To: {} | Subject: {}",
                idempotencyKey,
                request.to(),
                request.subject()
        );

        return true;
    }
}