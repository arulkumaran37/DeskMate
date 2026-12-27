package com.deskmate.dto;

import com.deskmate.entity.Faq;

import java.time.Instant;

public record FaqResponse(
    Long id,
    String question,
    String answer,
    Instant createdAt,
    Instant updatedAt
) {
    public static FaqResponse from(Faq faq) {
        return new FaqResponse(
            faq.getId(),
            faq.getQuestion(),
            faq.getAnswer(),
            faq.getCreatedAt(),
            faq.getUpdatedAt()
        );
    }
}
