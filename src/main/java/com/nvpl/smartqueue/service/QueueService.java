package com.nvpl.smartqueue.service;

import com.nvpl.smartqueue.dto.QueueRequest;
import com.nvpl.smartqueue.dto.QueueResponse;
import com.nvpl.smartqueue.enums.QueueStatus;
import com.nvpl.smartqueue.exception.InvalidQueueOperationException;
import com.nvpl.smartqueue.exception.QueueEntryNotFoundException;
import com.nvpl.smartqueue.mapper.QueueMapper;
import com.nvpl.smartqueue.model.QueueEntity;
import com.nvpl.smartqueue.repository.QueueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class QueueService {
    private final QueueRepository queueRepository;
    private final QueueMapper queueMapper;
    private final MessageService messageService;

    public QueueResponse addToQueue(QueueRequest request) {
        QueueEntity saved = queueRepository.save(queueMapper.toEntity(request));
        return queueMapper.toResponse(saved, calculatePosition(saved));
    }

    @Transactional(readOnly = true)
    public List<QueueResponse> getQueue() {
        List<QueueEntity> waiting = queueRepository.findByStatusOrderByIdAsc(QueueStatus.WAITING);
        List<QueueResponse> result = new ArrayList<>();
        for (int i = 0; i < waiting.size(); i++) {
            QueueEntity entity = waiting.get(i);
            long position = i + 1;
            result.add(queueMapper.toResponse(entity, position));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public QueueResponse getById(Long id) {
        QueueEntity entity = queueRepository.findById(id)
                .orElseThrow(() -> new QueueEntryNotFoundException(
                        messageService.getMessage("queue.entry.not.found", String.valueOf(id))));
        return queueMapper.toResponse(entity, calculatePosition(entity));
    }

    @Transactional
    public void deleteById(Long id) {
        QueueEntity entity = queueRepository.findByIdForUpdate(id).orElseThrow(() -> new QueueEntryNotFoundException(messageService.getMessage("queue.entry.not.found", String.valueOf(id))));
        if (entity.getStatus() != QueueStatus.WAITING) {
            throw new InvalidQueueOperationException(
                    messageService.getMessage("queue.entry.cannot.remove"));
        }
        queueRepository.delete(entity);
    }
    @Transactional
    public QueueResponse callNext() {
        QueueEntity entity = queueRepository.findNextWaitingForUpdate()
                .orElseThrow(() -> new QueueEntryNotFoundException(
                        messageService.getMessage("queue.empty")));

        entity.setStatus(QueueStatus.SERVING);
        return queueMapper.toResponse(queueRepository.save(entity), null);
    }

    @Transactional
    public QueueResponse complete(Long id) {
        QueueEntity entity = queueRepository.findByIdForUpdate(id).orElseThrow(() -> new QueueEntryNotFoundException(messageService.getMessage("queue.entry.not.found", String.valueOf(id))));
        if (entity.getStatus() != QueueStatus.SERVING) {
            throw new InvalidQueueOperationException(
                    messageService.getMessage("queue.entry.cannot.complete"));
        }
        entity.setStatus(QueueStatus.COMPLETED);
        return queueMapper.toResponse(queueRepository.save(entity), null);
    }







        private Long calculatePosition(QueueEntity entity) {
        if (entity.getStatus() != QueueStatus.WAITING) {
            return null;
        }
        return queueRepository.countByStatusAndIdLessThan(QueueStatus.WAITING, entity.getId()) + 1;
    }

}

