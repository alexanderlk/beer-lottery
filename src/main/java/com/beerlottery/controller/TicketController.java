package com.beerlottery.controller;

import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import com.beerlottery.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    /**
     * GET /api/tickets
     * Returns all sold tickets, ordered by number.
     */
    @GetMapping
    public Flux<Ticket> getAllTickets() {
        return ticketService.getAllTickets();
    }

    /**
     * POST /api/tickets/buy
     * Accepts a list of purchase requests.
     * Each entry may specify a ticket number or leave it null for a random pick.
     *
     * Example body:
     * [
     *   { "owner": "Alice", "number": 7 },
     *   { "owner": "Bob",   "number": null }
     * ]
     */
    @PostMapping("/buy")
    @ResponseStatus(HttpStatus.CREATED)
    public Flux<Ticket> buyTickets(@RequestBody @Valid List<@Valid BuyTicketRequest> requests) {
        return ticketService.buyTickets(requests);
    }

    // ── error handling ───────────────────────────────────────────────────────

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Mono<ProblemDetail> handleConflict(IllegalStateException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setTitle("Ticket Conflict");
        return Mono.just(detail);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Mono<ProblemDetail> handleBadRequest(IllegalArgumentException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        detail.setTitle("Invalid Request");
        return Mono.just(detail);
    }
}
