package com.nvpl.smartqueue.model;

import com.nvpl.smartqueue.enums.QueueStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;


@Entity
@Table(name = "queue_entries")
@Getter
@Setter
@NoArgsConstructor
public class QueueEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QueueStatus status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}

