package com.TaskManagement.TaskManager.Repository;

import com.TaskManagement.TaskManager.Model.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface IdempotencyRepository
        extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord>
    findByUserIdAndIdempotencyKey(
            Long userId,
            String idempotencyKey
    );

    long deleteByExpiresAtBefore(
            LocalDateTime currentTime
    );
}