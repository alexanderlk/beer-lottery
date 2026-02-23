package com.beerlottery.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.OffsetDateTime;

@Table("ticket")
public record Ticket(
        @Id Integer number,
        String owner,
        OffsetDateTime boughtAt
) {}
