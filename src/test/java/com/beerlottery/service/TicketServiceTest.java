package com.beerlottery.service;

import com.beerlottery.model.BuyTicketRequest;
import com.beerlottery.model.Ticket;
import com.beerlottery.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit tests for TicketService — no Spring context, no database, no containers.
 * The repository is mocked with Mockito so we can test service logic in isolation.
 */
@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    TicketRepository repository;

    TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(repository);
    }

    @Test
    @DisplayName("getAllTickets delegates to repository and returns results")
    void getAllTickets_returnsRepositoryResults() {
        var t1 = new Ticket(5,  "Alice", OffsetDateTime.now());
        var t2 = new Ticket(12, "Bob",   OffsetDateTime.now());
        when(repository.findAllByOrderByNumberAsc()).thenReturn(Flux.just(t1, t2));

        StepVerifier.create(service.getAllTickets())
                .expectNext(t1)
                .expectNext(t2)
                .verifyComplete();
    }

    @Test
    @DisplayName("buyTickets with a specific number saves and returns the ticket")
    void buyTickets_specificNumber_success() {
        var saved = new Ticket(7, "Alice", OffsetDateTime.now());
        when(repository.save(any())).thenReturn(Mono.just(saved));

        StepVerifier.create(service.buyTickets(List.of(new BuyTicketRequest("Alice", 7))))
                .assertNext(t -> {
                    assertThat(t.number()).isEqualTo(7);
                    assertThat(t.owner()).isEqualTo("Alice");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("buyTickets with null number picks a random available number")
    void buyTickets_randomNumber_success() {
        var saved = new Ticket(42, "Bob", OffsetDateTime.now());
        when(repository.findRandomAvailableNumber()).thenReturn(Mono.just(42));
        when(repository.save(any())).thenReturn(Mono.just(saved));

        StepVerifier.create(service.buyTickets(List.of(new BuyTicketRequest("Bob", null))))
                .assertNext(t -> assertThat(t.number()).isEqualTo(42))
                .verifyComplete();
    }

    @Test
    @DisplayName("buyTickets emits error when no tickets are left")
    void buyTickets_noTicketsLeft_emitsError() {
        when(repository.findRandomAvailableNumber()).thenReturn(Mono.empty());

        StepVerifier.create(service.buyTickets(List.of(new BuyTicketRequest("Charlie", null))))
                .expectErrorMatches(ex ->
                        ex instanceof IllegalStateException &&
                        ex.getMessage().contains("No tickets left"))
                .verify();
    }

    @Test
    @DisplayName("buyTickets emits error for out-of-range number")
    void buyTickets_outOfRange_emitsError() {
        StepVerifier.create(service.buyTickets(List.of(new BuyTicketRequest("Dave", 101))))
                .expectErrorMatches(ex ->
                        ex instanceof IllegalArgumentException &&
                        ex.getMessage().contains("101"))
                .verify();
    }

}
