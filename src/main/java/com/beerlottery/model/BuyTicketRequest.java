package com.beerlottery.model;

import jakarta.validation.constraints.NotBlank;

/**
 * Represents a single ticket purchase request.
 * If {@code number} is null, a random available number will be assigned.
 */
public record BuyTicketRequest(
        @NotBlank String owner,
        Integer number   // nullable → random assignment
) {}
