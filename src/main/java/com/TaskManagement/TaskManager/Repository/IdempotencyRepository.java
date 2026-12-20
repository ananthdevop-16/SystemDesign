package com.TaskManagement.TaskManager.Repository;

import com.TaskManagement.TaskManager.Model.IdempotencyRecord;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface IdempotencyRepository
        extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord>
    findByUserIdAndIdempotencyKey(
            Integer userId,
            String idempotencyKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM IdempotencyRecord r
            WHERE r.userId = :userId
            AND r.idempotencyKey = :key
            """)
    Optional<IdempotencyRecord> findForUpdate(
            @Param("userId") Integer userId,
            @Param("key") String key
    );

    long deleteByExpiresAtBefore(
            LocalDateTime currentTime
    );
}