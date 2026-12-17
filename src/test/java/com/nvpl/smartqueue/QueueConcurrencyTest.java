package com.nvpl.smartqueue;

import com.nvpl.smartqueue.dto.QueueRequest;
import com.nvpl.smartqueue.enums.QueueStatus;
import com.nvpl.smartqueue.repository.QueueRepository;
import com.nvpl.smartqueue.service.QueueService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:postgresql://localhost:5432/smart_queue_test_db")
class QueueConcurrencyTest {

    @Autowired
    private QueueService queueService;

    @Autowired
    private QueueRepository queueRepository;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        queueRepository.deleteAll();
    }

    @Test
    void concurrentNextCalls_neverReturnSameCustomerTwice() throws Exception {
        int count = 10;
        for (int i = 1; i <= count; i++) {
            queueService.addToQueue(new QueueRequest("Customer " + i));
        }

        ExecutorService pool = Executors.newFixedThreadPool(count);
        CountDownLatch ready = new CountDownLatch(count);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> futures = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                return queueService.callNext().getId();
            }));
        }

        ready.await();
        start.countDown();

        Set<Long> calledIds = new HashSet<>();
        for (Future<Long> future : futures) {
            calledIds.add(future.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertEquals(count, calledIds.size());
        assertEquals(0, queueRepository.findByStatusOrderByIdAsc(QueueStatus.WAITING).size());
    }
}