package com.example.eventwaitlist;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record EventCreateRequest(
        @NotBlank(message = "행사 이름을 입력해주세요") String name,
        @Min(value = 1, message = "정원은 1명 이상이어야 해요") int capacity
) {
}