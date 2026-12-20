package com.TaskManagement.TaskManager.Worker;

import com.TaskManagement.TaskManager.Repository.IdempotencyRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class IdempotencyCleanupWorker {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    IdempotencyCleanupWorker.class
            );

    private final IdempotencyRepository
            idempotencyRepository;

    public IdempotencyCleanupWorker(
            IdempotencyRepository idempotencyRepository
    ) {

        this.idempotencyRepository =
                idempotencyRepository;
    }

    @Transactional
    @Scheduled(
            fixedDelayString =
                    "${idempotency.cleanup.delay-ms:3600000}"
    )
    public void cleanupExpiredKeys() {

        long deletedCount =
                idempotencyRepository
                        .deleteByExpiresAtBefore(
                                LocalDateTime.now()
                        );

        if (deletedCount > 0) {

            logger.info(
                    "Deleted {} expired idempotency records",
                    deletedCount
            );
        }
    }
}