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

    //Check whether a request was already processed
    Optional<IdempotencyRecord>
    findByUserIdAndIdempotencyKey(
            Integer userId,
            String idempotencyKey
    );

    //Retrieve and lock a record to handle concurrent requests
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM IdempotencyRecord r
            WHERE r.userId = :userId
            AND r.idempotencyKey = :key
            """)
    //This method retrieves an idempotency record for a specific user and key,
    // applying a pessimistic write lock to prevent concurrent modifications.
    // It is useful for ensuring that only one request with the same idempotency key is processed at a time, avoiding duplicate processing of requests.
    Optional<IdempotencyRecord> findForUpdate(
            @Param("userId") Integer userId,
            @Param("key") String key
    );

    //Delete expired idempotency records
    long deleteByExpiresAtBefore(
            LocalDateTime currentTime
    );
}