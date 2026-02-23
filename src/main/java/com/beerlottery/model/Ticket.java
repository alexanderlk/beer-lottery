package com.beerlottery.model;

import java.time.Instant;

public record Ticket(
        int number,
        String owner,
        Instant boughtAt
) {}
