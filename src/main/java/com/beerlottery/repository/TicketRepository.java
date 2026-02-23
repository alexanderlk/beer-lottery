package com.beerlottery.repository;

import com.beerlottery.model.Ticket;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store for lottery tickets.
 * Keys are ticket numbers (1–100).
 */
@Repository
public class TicketRepository {

    private static final int MIN = 1;
    private static final int MAX = 100;

    // number → Ticket (only sold tickets are stored here)
    private final Map<Integer, Ticket> sold = new ConcurrentHashMap<>();

    // All valid ticket numbers
    private final Set<Integer> allNumbers;

    public TicketRepository() {
        Set<Integer> numbers = new LinkedHashSet<>();
        for (int i = MIN; i <= MAX; i++) numbers.add(i);
        this.allNumbers = Collections.unmodifiableSet(numbers);
    }

    /** Returns every sold ticket, ordered by ticket number. */
    public Flux<Ticket> findAll() {
        return Flux.fromIterable(
                sold.values().stream()
                        .sorted(Comparator.comparingInt(Ticket::number))
                        .toList()
        );
    }

    /**
     * Atomically attempts to sell the given ticket number.
     * Returns the saved ticket or empty if the number was already taken.
     */
    public Mono<Ticket> save(Ticket ticket) {
        if (!allNumbers.contains(ticket.number())) {
            return Mono.error(new IllegalArgumentException(
                    "Ticket number %d is out of range (%d–%d)".formatted(ticket.number(), MIN, MAX)));
        }
        Ticket existing = sold.putIfAbsent(ticket.number(), ticket);
        return existing == null ? Mono.just(ticket) : Mono.empty();
    }

    /** Returns a random number that has not been sold yet, if any. */
    public Mono<Integer> randomAvailableNumber() {
        List<Integer> available = allNumbers.stream()
                .filter(n -> !sold.containsKey(n))
                .toList();
        if (available.isEmpty()) return Mono.empty();
        int pick = available.get(new Random().nextInt(available.size()));
        return Mono.just(pick);
    }

    public boolean isSold(int number) {
        return sold.containsKey(number);
    }

    public int totalAvailable() {
        return (int) allNumbers.stream().filter(n -> !sold.containsKey(n)).count();
    }

    /** Clears all sold tickets — intended for use in tests only. */
    public void reset() {
        sold.clear();
    }
}
