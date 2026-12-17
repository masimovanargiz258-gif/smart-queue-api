package com.nvpl.smartqueue.mapper;

import com.nvpl.smartqueue.dto.QueueRequest;
import com.nvpl.smartqueue.dto.QueueResponse;
import com.nvpl.smartqueue.enums.QueueStatus;
import com.nvpl.smartqueue.model.QueueEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class QueueMapper {

    public QueueEntity toEntity(QueueRequest request) {
        QueueEntity entity = new QueueEntity();
        entity.setName(request.getName().trim());
        entity.setStatus(QueueStatus.WAITING);
        entity.setCreatedAt(Instant.now());
        return entity;
    }

    public QueueResponse toResponse(QueueEntity entity, Long position) {
        return new QueueResponse(entity.getId(), entity.getName(),
                entity.getStatus(), entity.getCreatedAt(), position);
    }
}