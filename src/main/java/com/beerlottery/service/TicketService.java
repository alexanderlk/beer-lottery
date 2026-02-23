package com.beerlottery.service;

import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import com.beerlottery.repository.TicketRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class TicketService {

    private final TicketRepository repository;

    public TicketService(TicketRepository repository) {
        this.repository = repository;
    }

    public Flux<Ticket> getAllTickets() {
        return repository.findAllByOrderByNumberAsc();
    }

    public Flux<Ticket> buyTickets(List<BuyTicketRequest> requests) {
        return Flux.fromIterable(requests)
                .concatMap(this::buyOne);
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private Mono<Ticket> buyOne(BuyTicketRequest req) {
        return req.number() != null
                ? buySpecific(req.owner(), req.number())
                : buyRandom(req.owner());
    }

    private Mono<Ticket> buySpecific(String owner, int number) {
        if (number < 1 || number > 100) {
            return Mono.error(new IllegalArgumentException(
                    "Ticket number %d is out of range (1–100)".formatted(number)));
        }
        return repository.save(new Ticket(number, owner, OffsetDateTime.now()))
                .onErrorMap(DataIntegrityViolationException.class, ex ->
                        new IllegalStateException("Ticket #%d is already taken".formatted(number)));
    }

    private Mono<Ticket> buyRandom(String owner) {
        return repository.findRandomAvailableNumber()
                .switchIfEmpty(Mono.error(new IllegalStateException("No tickets left!")))
                .flatMap(number -> repository.save(new Ticket(number, owner, OffsetDateTime.now()))
                        // Tiny race: retry once if another buyer grabbed the same number
                        .onErrorResume(DataIntegrityViolationException.class, ex -> buyRandom(owner)));
    }
}
