package com.beerlottery.service;

import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import com.beerlottery.repository.TicketRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

@Service
public class TicketService {

    private final TicketRepository repository;

    public TicketService(TicketRepository repository) {
        this.repository = repository;
    }

    /** Returns all sold tickets sorted by number. */
    public Flux<Ticket> getAllTickets() {
        return repository.findAll();
    }

    /**
     * Processes a list of purchase requests sequentially.
     * Each request either picks a specific number or gets a random one.
     * Returns the list of successfully purchased tickets.
     * Emits an error if a requested number is already taken or out of range.
     */
    public Flux<Ticket> buyTickets(List<BuyTicketRequest> requests) {
        return Flux.fromIterable(requests)
                .concatMap(this::buyOne);
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private Mono<Ticket> buyOne(BuyTicketRequest req) {
        if (req.number() != null) {
            return buySpecific(req.owner(), req.number());
        }
        return buyRandom(req.owner());
    }

    private Mono<Ticket> buySpecific(String owner, int number) {
        Ticket ticket = new Ticket(number, owner, Instant.now());
        return repository.save(ticket)
                .switchIfEmpty(Mono.error(new IllegalStateException(
                        "Ticket #%d is already taken".formatted(number))));
    }

    private Mono<Ticket> buyRandom(String owner) {
        return repository.randomAvailableNumber()
                .switchIfEmpty(Mono.error(new IllegalStateException("No tickets left!")))
                .flatMap(number -> {
                    Ticket ticket = new Ticket(number, owner, Instant.now());
                    // Retry once on the tiny chance of a race condition
                    return repository.save(ticket)
                            .switchIfEmpty(buyRandom(owner));
                });
    }
}
