package com.beerlottery.controller;

import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import com.beerlottery.service.TicketService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * Sliced WebFlux tests — only the controller layer is loaded, the service is mocked.
 * These run much faster than integration tests and verify controller/routing behaviour.
 */
@WebFluxTest(TicketController.class)
class TicketControllerSliceTest {

    @Autowired
    WebTestClient client;

    @MockitoBean
    TicketService ticketService;

    // ── GET /api/tickets ─────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/tickets streams all tickets as JSON")
    void listTickets_returnsAllTickets() {
        var t1 = new Ticket(5,  "Alice", OffsetDateTime.now());
        var t2 = new Ticket(12, "Bob",   OffsetDateTime.now());
        when(ticketService.getAllTickets()).thenReturn(Flux.just(t1, t2));

        client.get().uri("/api/tickets")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Ticket.class)
                .hasSize(2);
    }

    @Test
    @DisplayName("GET /api/tickets returns 200 with empty list when no tickets sold")
    void listTickets_emptyWhenNoneSold() {
        when(ticketService.getAllTickets()).thenReturn(Flux.empty());

        client.get().uri("/api/tickets")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Ticket.class)
                .hasSize(0);
    }

    // ── POST /api/tickets/buy ─────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/tickets/buy returns 201 with purchased tickets")
    void buyTickets_returns201() {
        var bought = new Ticket(7, "Charlie", OffsetDateTime.now());
        when(ticketService.buyTickets(anyList())).thenReturn(Flux.just(bought));

        var request = List.of(new BuyTicketRequest("Charlie", 7));

        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBodyList(Ticket.class)
                .hasSize(1);
    }

    @Test
    @DisplayName("POST /api/tickets/buy propagates conflict from service as 409")
    void buyTickets_conflict_returns409() {
        when(ticketService.buyTickets(anyList()))
                .thenReturn(Flux.error(new IllegalStateException("Ticket #7 is already taken")));

        var request = List.of(new BuyTicketRequest("Diana", 7));

        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Ticket Conflict")
                .jsonPath("$.detail").isEqualTo("Ticket #7 is already taken");
    }

    @Test
    @DisplayName("POST /api/tickets/buy with invalid body returns 400")
    void buyTickets_invalidBody_returns400() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("[{\"owner\": \"\", \"number\": 5}]")
                .exchange()
                .expectStatus().isBadRequest();
    }
}
