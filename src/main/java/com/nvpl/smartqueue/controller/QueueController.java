package com.nvpl.smartqueue.controller;

import com.nvpl.smartqueue.dto.QueueRequest;
import com.nvpl.smartqueue.dto.QueueResponse;
import com.nvpl.smartqueue.service.QueueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/queue")
//@Tag(name = "Queue API", description = "API for managing queues")
@RequiredArgsConstructor
public class QueueController {
    private final QueueService queueService;

     @PostMapping
     @ResponseStatus(HttpStatus.CREATED)
     //@Operation(summary = "Add queue");
     public QueueResponse addToQueue(@Valid @RequestBody QueueRequest request) {
         return queueService.addToQueue(request);
     }
     @GetMapping
     @ResponseStatus(HttpStatus.OK)
     public List<QueueResponse> getQueue() {
     return queueService.getQueue();
     }

    @GetMapping("/{id}")
    public QueueResponse getById(@PathVariable Long id) {
        return queueService.getById(id);
    }
     @DeleteMapping("/{id}")
     @ResponseStatus(HttpStatus.NO_CONTENT)
     public void deleteById(@PathVariable Long id) {
         queueService.deleteById(id);
     }
     @PostMapping("/next")
     @ResponseStatus(HttpStatus.OK)
     public QueueResponse callNext() {
         return queueService.callNext();
     }
     @PostMapping("/{id}/complete")
     public QueueResponse complete(@PathVariable Long id) {
        return queueService.complete(id);
    }
}
