package com.nvpl.smartqueue.repository;

import com.nvpl.smartqueue.enums.QueueStatus;
import com.nvpl.smartqueue.model.QueueEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QueueRepository extends JpaRepository<QueueEntity, Long> {
    long countByStatusAndIdLessThan(QueueStatus status, Long id);

    List<QueueEntity> findByStatusOrderByIdAsc(QueueStatus status);

    Optional<QueueEntity> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM QueueEntity q WHERE q.id = :id")
    Optional<QueueEntity> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            SELECT * FROM queue_entries
            WHERE status = 'WAITING'
            ORDER BY id
            LIMIT 1
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<QueueEntity> findNextWaitingForUpdate();
}
