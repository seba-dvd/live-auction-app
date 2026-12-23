package ro.unitbv.liveauction.auction.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class StubWalletClientTest {

    final StubWalletClient client = new StubWalletClient();

    @Test
    void acceptsReservationsUpToTheInitialBalance() {
        assertThatCode(() -> client.reserve("ana.pop", 42, 1000)).doesNotThrowAnyException();
        assertInsufficientFunds("dan.ionescu", 42, 1001);
    }

    @Test
    void reservingAgainReplacesTheAmount() {
        client.reserve("ana.pop", 42, 600);

        assertThatCode(() -> client.reserve("ana.pop", 42, 900)).doesNotThrowAnyException();
    }

    @Test
    void reservationsOfAllAuctionsShareTheBalance() {
        client.reserve("ana.pop", 42, 600);

        assertInsufficientFunds("ana.pop", 43, 401);
        client.reserve("ana.pop", 43, 400);
    }

    @Test
    void releaseFreesTheAmountAndIsIdempotent() {
        client.reserve("ana.pop", 42, 1000);

        client.release("ana.pop", 42);
        client.release("ana.pop", 42);

        assertThatCode(() -> client.reserve("ana.pop", 43, 1000)).doesNotThrowAnyException();
    }

    @Test
    void settleMovesTheMoneyOnceAndReleasesAllReservations() {
        client.reserve("ana.pop", 42, 180);
        client.reserve("dan.ionescu", 42, 170);
        SettlementRequest request = new SettlementRequest(42, "ana.pop", "ion.vanzatorul", 180L);

        assertThat(client.settle(request)).isEqualTo(new SettlementResult(42, false));
        assertThat(client.settle(request)).isEqualTo(new SettlementResult(42, true));

        assertInsufficientFunds("ana.pop", 43, 821);
        client.reserve("ana.pop", 43, 820);
        client.reserve("dan.ionescu", 43, 1000);
        assertInsufficientFunds("ion.vanzatorul", 43, 1181);
        client.reserve("ion.vanzatorul", 43, 1180);
    }

    @Test
    void settleWithoutBidsMovesNoMoney() {
        assertThat(client.settle(new SettlementRequest(43, null, "ion.vanzatorul", null)))
                .isEqualTo(new SettlementResult(43, false));

        assertInsufficientFunds("ion.vanzatorul", 44, 1001);
    }

    private void assertInsufficientFunds(String username, long auctionId, long amount) {
        assertThatThrownBy(() -> client.reserve(username, auctionId, amount))
                .isInstanceOfSatisfying(WalletException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(WalletException.INSUFFICIENT_FUNDS));
    }
}
