package com.nvpl.smartqueue.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nvpl.smartqueue.enums.QueueStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class QueueResponse {
    private Long id;
    private String name;
    private QueueStatus status;
    private Instant createdAt;
    private Long position;

}
