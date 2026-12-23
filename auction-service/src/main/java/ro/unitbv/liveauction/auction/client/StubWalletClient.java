package ro.unitbv.liveauction.auction.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * In-memory wallets for running auction-service without user-service (ADR-003). Every username exists and starts with
 * {@value #INITIAL_BALANCE} coins; everything is lost at restart.
 */
@Component
@Profile("stub")
public class StubWalletClient implements WalletClient {

    static final long INITIAL_BALANCE = 1000;

    private final Map<String, Long> balances = new HashMap<>();
    /** auctionId -> username -> reserved amount. */
    private final Map<Long, Map<String, Long>> reservations = new HashMap<>();
    private final Set<Long> settledAuctions = new HashSet<>();

    @Override
    public synchronized void reserve(String username, long auctionId, long amount) {
        if (balance(username) - reservedElsewhere(username, auctionId) < amount) {
            throw WalletException.insufficientFunds(null);
        }
        reservations.computeIfAbsent(auctionId, id -> new HashMap<>()).put(username, amount);
    }

    @Override
    public synchronized void release(String username, long auctionId) {
        Map<String, Long> ofAuction = reservations.get(auctionId);
        if (ofAuction != null) {
            ofAuction.remove(username);
        }
    }

    @Override
    public synchronized SettlementResult settle(SettlementRequest request) {
        long auctionId = request.auctionId();
        if (settledAuctions.contains(auctionId)) {
            return new SettlementResult(auctionId, true);
        }
        String winner = request.winnerUsername();
        if (winner != null) {
            long amount = request.amount();
            if (balance(winner) - reservedElsewhere(winner, auctionId) < amount) {
                throw WalletException.insufficientFunds(null);
            }
            balances.put(winner, balance(winner) - amount);
            balances.put(request.sellerUsername(), balance(request.sellerUsername()) + amount);
        }
        reservations.remove(auctionId);
        settledAuctions.add(auctionId);
        return new SettlementResult(auctionId, false);
    }

    private long balance(String username) {
        return balances.getOrDefault(username, INITIAL_BALANCE);
    }

    /** What the user has reserved for the other auctions. */
    private long reservedElsewhere(String username, long auctionId) {
        return reservations.entrySet().stream()
                .filter(entry -> entry.getKey() != auctionId)
                .mapToLong(entry -> entry.getValue().getOrDefault(username, 0L))
                .sum();
    }
}
