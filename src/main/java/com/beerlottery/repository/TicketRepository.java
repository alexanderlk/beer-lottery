package com.beerlottery.repository;

import com.beerlottery.model.Ticket;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface TicketRepository extends ReactiveCrudRepository<Ticket, Integer> {

    /** All sold tickets ordered by number. */
    Flux<Ticket> findAllByOrderByNumberAsc();

    /** Pick a random available number that hasn't been sold yet. */
    @Query("""
            SELECT generate_series AS number
            FROM   generate_series(1, 100)
            WHERE  generate_series NOT IN (SELECT number FROM ticket)
            ORDER  BY random()
            LIMIT  1
            """)
    Mono<Integer> findRandomAvailableNumber();
}
