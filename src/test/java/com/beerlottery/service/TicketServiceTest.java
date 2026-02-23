package com.beerlottery.service;

import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import com.beerlottery.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for TicketService — uses the real in-memory repository (no mocks)
 * so each test gets a fresh, isolated state via a new repository instance.
 */
class TicketServiceTest {

    private TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(new TicketRepository());
    }

    @Test
    @DisplayName("getAllTickets returns empty flux when nothing is sold")
    void getAllTickets_emptyInitially() {
        StepVerifier.create(service.getAllTickets())
                .verifyComplete();
    }

    @Test
    @DisplayName("buyTickets with a specific number saves and returns the ticket")
    void buyTickets_specificNumber_success() {
        var request = List.of(new BuyTicketRequest("Alice", 7));

        StepVerifier.create(service.buyTickets(request))
                .assertNext(ticket -> {
                    assertThat(ticket.number()).isEqualTo(7);
                    assertThat(ticket.owner()).isEqualTo("Alice");
                    assertThat(ticket.boughtAt()).isNotNull();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("buyTickets with null number assigns a number in range 1–100")
    void buyTickets_randomNumber_inRange() {
        var request = List.of(new BuyTicketRequest("Bob", null));

        StepVerifier.create(service.buyTickets(request))
                .assertNext(ticket -> {
                    assertThat(ticket.number()).isBetween(1, 100);
                    assertThat(ticket.owner()).isEqualTo("Bob");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("buyTickets processes a mixed batch in order")
    void buyTickets_mixedBatch_inOrder() {
        var requests = List.of(
                new BuyTicketRequest("Charlie", 10),
                new BuyTicketRequest("Diana",   null),
                new BuyTicketRequest("Eve",     20)
        );

        StepVerifier.create(service.buyTickets(requests))
                .assertNext(t -> {
                    assertThat(t.number()).isEqualTo(10);
                    assertThat(t.owner()).isEqualTo("Charlie");
                })
                .assertNext(t -> assertThat(t.number()).isBetween(1, 100))
                .assertNext(t -> {
                    assertThat(t.number()).isEqualTo(20);
                    assertThat(t.owner()).isEqualTo("Eve");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Buying the same specific number twice emits an error")
    void buyTickets_duplicateSpecificNumber_emitsError() {
        // Buy #42 first
        service.buyTickets(List.of(new BuyTicketRequest("Frank", 42))).blockLast();

        // Try to buy #42 again
        StepVerifier.create(service.buyTickets(List.of(new BuyTicketRequest("Grace", 42))))
                .expectErrorMatches(ex ->
                        ex instanceof IllegalStateException &&
                        ex.getMessage().contains("42") &&
                        ex.getMessage().contains("taken"))
                .verify();
    }

    @Test
    @DisplayName("Buying an out-of-range number emits an error")
    void buyTickets_outOfRange_emitsError() {
        StepVerifier.create(service.buyTickets(List.of(new BuyTicketRequest("Hank", 101))))
                .expectErrorMatches(ex ->
                        ex instanceof IllegalArgumentException &&
                        ex.getMessage().contains("101"))
                .verify();
    }

    @Test
    @DisplayName("Sold tickets are visible in getAllTickets, sorted by number")
    void getAllTickets_showsSoldTickets_sortedByNumber() {
        // Buy in non-sequential order
        service.buyTickets(List.of(
                new BuyTicketRequest("Iris", 50),
                new BuyTicketRequest("Jack", 25)
        )).blockLast();

        StepVerifier.create(service.getAllTickets())
                .assertNext(t -> assertThat(t.number()).isEqualTo(25))
                .assertNext(t -> assertThat(t.number()).isEqualTo(50))
                .verifyComplete();
    }
}
