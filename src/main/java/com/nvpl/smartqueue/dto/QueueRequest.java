package com.nvpl.smartqueue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class QueueRequest {
    @NotBlank(message = "{queue.name.required}")
    @Size(max = 100, message = "{queue.name.size}")
    private String name;
}
