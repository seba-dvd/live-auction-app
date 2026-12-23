package ro.unitbv.liveauction.auction.client;

import java.util.function.Supplier;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Calls the internal wallet API of user-service. It never retries: the caller may hold the lock on the auction row.
 */
@Component
@Profile("!stub")
public class HttpWalletClient implements WalletClient {

    private static final String RESERVATIONS = "/internal/wallet/reservations";
    private static final String SETTLEMENTS = "/internal/wallet/settlements";

    private final RestClient restClient;

    public HttpWalletClient(RestClient userServiceRestClient) {
        this.restClient = userServiceRestClient;
    }

    @Override
    public void reserve(String username, long auctionId, long amount) {
        call(() -> restClient.put()
                .uri(RESERVATIONS)
                .body(new ReservationRequest(username, auctionId, amount))
                .retrieve()
                .toBodilessEntity());
    }

    @Override
    public void release(String username, long auctionId) {
        call(() -> restClient.delete()
                .uri(RESERVATIONS + "?username={username}&auctionId={auctionId}", username, auctionId)
                .retrieve()
                .toBodilessEntity());
    }

    @Override
    public SettlementResult settle(SettlementRequest request) {
        return call(() -> restClient.post()
                .uri(SETTLEMENTS)
                .body(request)
                .retrieve()
                .body(SettlementResult.class));
    }

    /**
     * 409 becomes INSUFFICIENT_FUNDS; a 5xx, a timeout or a refused connection becomes SERVICE_UNAVAILABLE. Any other
     * status (400, 401, 404) means a bug or a wrong INTERNAL_API_KEY, so the original exception goes on.
     */
    private static <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)) {
                throw WalletException.insufficientFunds(ex);
            }
            if (ex.getStatusCode().is5xxServerError()) {
                throw WalletException.serviceUnavailable(ex);
            }
            throw ex;
        } catch (RestClientException ex) {
            throw WalletException.serviceUnavailable(ex);
        }
    }

    /** Body of PUT /internal/wallet/reservations. */
    private record ReservationRequest(String username, long auctionId, long amount) {
    }
}
