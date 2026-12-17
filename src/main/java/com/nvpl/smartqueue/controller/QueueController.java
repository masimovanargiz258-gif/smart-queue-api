package com.nvpl.smartqueue.controller;

import com.nvpl.smartqueue.dto.QueueRequest;
import com.nvpl.smartqueue.dto.QueueResponse;
import com.nvpl.smartqueue.service.QueueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/queue")
@Tag(name = "Queue API", description = "API for managing queues")
@RequiredArgsConstructor
public class QueueController {
    private final QueueService queueService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add customer to the queue")
    public QueueResponse addToQueue(@Valid @RequestBody QueueRequest request) {
        return queueService.addToQueue(request);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Get waiting customers in queue order")
    public List<QueueResponse> getQueue() {
        return queueService.getQueue();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer by id with queue position")
    public QueueResponse getById(@PathVariable Long id) {
        return queueService.getById(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a waiting customer from the queue")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable Long id) {
        queueService.deleteById(id);
    }

    @PostMapping("/next")
    @Operation(summary = "Call the next waiting customer",
            description = "Marks the first waiting customer as SERVING; row lock prevents double calls.")
    @ResponseStatus(HttpStatus.OK)
    public QueueResponse callNext() {
        return queueService.callNext();
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Complete service of a customer who is being served")
    public QueueResponse complete(@PathVariable Long id) {
        return queueService.complete(id);
    }
}
