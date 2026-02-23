package com.beerlottery.controller;

import com.beerlottery.IntegrationTestBase;
import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TicketControllerIntegrationTest extends IntegrationTestBase {

    @Autowired
    WebTestClient client;

    // ── GET /api/tickets ─────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/tickets returns empty list on a clean database")
    void listTickets_emptyAtStart() {
        client.get().uri("/api/tickets")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Ticket.class)
                .hasSize(0);
    }

    // ── POST /api/tickets/buy ─────────────────────────────────────────────────

    @Test
    @DisplayName("Buy a ticket with a specific number")
    void buyTicket_specificNumber() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(new BuyTicketRequest("Alice", 42)))
                .exchange()
                .expectStatus().isCreated()
                .expectBodyList(Ticket.class)
                .hasSize(1)
                .value(tickets -> {
                    Ticket t = tickets.getFirst();
                    assertThat(t.number()).isEqualTo(42);
                    assertThat(t.owner()).isEqualTo("Alice");
                    assertThat(t.boughtAt()).isNotNull();
                });
    }

    @Test
    @DisplayName("Buy a ticket with a random number")
    void buyTicket_randomNumber() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(new BuyTicketRequest("Bob", null)))
                .exchange()
                .expectStatus().isCreated()
                .expectBodyList(Ticket.class)
                .hasSize(1)
                .value(tickets -> {
                    assertThat(tickets.getFirst().number()).isBetween(1, 100);
                    assertThat(tickets.getFirst().owner()).isEqualTo("Bob");
                });
    }

    @Test
    @DisplayName("Buy a mixed batch — some specific, some random")
    void buyTickets_mixedBatch() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(
                        new BuyTicketRequest("Charlie", 10),
                        new BuyTicketRequest("Diana",   null),
                        new BuyTicketRequest("Eve",     20)
                ))
                .exchange()
                .expectStatus().isCreated()
                .expectBodyList(Ticket.class)
                .hasSize(3)
                .value(tickets -> {
                    assertThat(tickets).extracting(Ticket::owner)
                            .containsExactly("Charlie", "Diana", "Eve");
                    assertThat(tickets.get(0).number()).isEqualTo(10);
                    assertThat(tickets.get(1).number()).isBetween(1, 100);
                    assertThat(tickets.get(2).number()).isEqualTo(20);
                });
    }

    @Test
    @DisplayName("Buying an already-taken number returns 409 Conflict")
    void buyTicket_alreadyTaken_returnsConflict() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(new BuyTicketRequest("Frank", 77)))
                .exchange()
                .expectStatus().isCreated();

        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(new BuyTicketRequest("Grace", 77)))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.detail").value((String detail) ->
                        assertThat(detail).contains("77").contains("taken"));
    }

    @Test
    @DisplayName("Buying an out-of-range number returns 400")
    void buyTicket_outOfRange_returnsBadRequest() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(new BuyTicketRequest("Hank", 999)))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.detail").value((String detail) ->
                        assertThat(detail).contains("999"));
    }

    @Test
    @DisplayName("Buying a ticket with a blank owner returns 400")
    void buyTicket_missingOwner_returnsBadRequest() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        [{"owner": "", "number": 5}]
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Sold tickets appear in GET /api/tickets, ordered by number")
    void listTickets_showsSoldTickets_orderedByNumber() {
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(
                        new BuyTicketRequest("Iris", 55),
                        new BuyTicketRequest("Jack", 33)
                ))
                .exchange()
                .expectStatus().isCreated();

        client.get().uri("/api/tickets")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Ticket.class)
                .value(tickets -> assertThat(tickets)
                        .extracting(Ticket::number)
                        .containsExactly(33, 55));
    }
}
