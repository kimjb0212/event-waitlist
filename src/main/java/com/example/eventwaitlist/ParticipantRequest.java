package com.example.eventwaitlist;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Locale;

public record ParticipantRequest(
        @NotBlank(message = "이름을 입력해주세요") String name,
        @NotBlank(message = "이메일을 입력해주세요")
        @Email(message = "이메일 형식이 올바르지 않아요") String email
) {
        public ParticipantRequest {
                if (name != null) {
                        name = name.trim();
                }
                if (email != null) {
                        email = email.trim().toLowerCase(Locale.ROOT);
                }
        }
}