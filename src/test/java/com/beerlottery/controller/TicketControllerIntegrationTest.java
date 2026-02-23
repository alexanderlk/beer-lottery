package com.beerlottery.controller;

import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import com.beerlottery.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full integration tests — the entire Spring Boot application is started
 * on a random port and real HTTP requests are made via WebTestClient.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class TicketControllerIntegrationTest {

    @Autowired
    WebTestClient client;

    @Autowired
    TicketRepository ticketRepository;

    @BeforeEach
    void resetState() {
        ticketRepository.reset();
    }

    // ── GET /api/tickets ─────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/tickets returns empty list on fresh start")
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
        var request = List.of(new BuyTicketRequest("Alice", 42));

        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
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
        var request = List.of(new BuyTicketRequest("Bob", null));

        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBodyList(Ticket.class)
                .hasSize(1)
                .value(tickets -> {
                    Ticket t = tickets.getFirst();
                    assertThat(t.number()).isBetween(1, 100);
                    assertThat(t.owner()).isEqualTo("Bob");
                });
    }

    @Test
    @DisplayName("Buy a mixed batch — some specific, some random")
    void buyTickets_mixedBatch() {
        var request = List.of(
                new BuyTicketRequest("Charlie", 10),
                new BuyTicketRequest("Diana",   null),
                new BuyTicketRequest("Eve",      20)
        );

        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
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
        // First purchase — should succeed
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(new BuyTicketRequest("Frank", 77)))
                .exchange()
                .expectStatus().isCreated();

        // Second purchase of same number — should fail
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
    @DisplayName("Buying a ticket with an out-of-range number returns 400")
    void buyTicket_outOfRange_returnsBadRequest() {
        var request = List.of(new BuyTicketRequest("Hank", 999));

        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.detail").value((String detail) ->
                        assertThat(detail).contains("999"));
    }

    @Test
    @DisplayName("Buying a ticket with a missing owner returns 400")
    void buyTicket_missingOwner_returnsBadRequest() {
        // Send raw JSON to bypass Java-side validation and hit server validation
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
        // Buy a few tickets in non-sequential order
        client.post().uri("/api/tickets/buy")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(
                        new BuyTicketRequest("Iris",  55),
                        new BuyTicketRequest("Jack",  33)
                ))
                .exchange()
                .expectStatus().isCreated();

        client.get().uri("/api/tickets")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Ticket.class)
                .value(tickets -> {
                    // Filter to just the ones we bought (other tests may have added more)
                    var ours = tickets.stream()
                            .filter(t -> t.number() == 33 || t.number() == 55)
                            .toList();
                    assertThat(ours).extracting(Ticket::number).containsExactly(33, 55);
                });
    }
}
