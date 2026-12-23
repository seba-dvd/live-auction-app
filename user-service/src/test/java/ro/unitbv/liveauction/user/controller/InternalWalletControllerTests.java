package ro.unitbv.liveauction.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

/** /internal/wallet/reservations and the X-Internal-Key filter, through the whole MVC + security stack. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InternalWalletControllerTests {

    @Autowired MockMvc mvc;

    @Value("${app.internal-api-key}")
    String internalKey;

    @Test
    void withoutTheInternalKeyTheAnswerIs401() throws Exception {
        mvc.perform(put("/internal/wallet/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content(reservation("anyone", 1, 1)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_KEY_INVALID"))
                .andExpect(jsonPath("$.instance").value("/internal/wallet/reservations"));
    }

    @Test
    void aWrongInternalKeyIs401() throws Exception {
        mvc.perform(delete("/internal/wallet/reservations?username=a&auctionId=1")
                        .header(UserHeaders.INTERNAL_KEY, internalKey + "x"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INTERNAL_KEY_INVALID"));
    }

    @Test
    void anEncodedInternalPathStillNeedsTheKey() throws Exception {
        mvc.perform(delete(URI.create("/%69nternal/wallet/reservations?username=ana&auctionId=1")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INTERNAL_KEY_INVALID"));
    }

    @Test
    void theFilterDoesNotTouchThePublicApi() throws Exception {
        mvc.perform(get("/api/wallet"))                  // no internal key: 401 from the missing X-User-Name only
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void reservingTwiceOnTheSameAuctionSetsTheAmount() throws Exception {
        TestRequests.register(mvc, "res.ana");

        mvc.perform(reserve("res.ana", 42, 150))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reserved").value(150));
        mvc.perform(reserve("res.ana", 42, 200))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("res.ana"))
                .andExpect(jsonPath("$.auctionId").value(42))
                .andExpect(jsonPath("$.amount").value(200))
                .andExpect(jsonPath("$.balance").value(1000))
                .andExpect(jsonPath("$.reserved").value(200))
                .andExpect(jsonPath("$.available").value(800));
    }

    @Test
    void reservingMoreThanTheFundsIs409() throws Exception {
        TestRequests.register(mvc, "res.poor");

        mvc.perform(reserve("res.poor", 7, 1001))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
    }

    @Test
    void reservingForAnUnknownUserIs404() throws Exception {
        mvc.perform(reserve("res.ghost", 7, 1))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void invalidBodyIs400() throws Exception {
        mvc.perform(reserve("res.ana", 42, 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void deletingTwiceAnswers204BothTimesAndReleasesTheCoins() throws Exception {
        TestRequests.register(mvc, "res.del");
        mvc.perform(reserve("res.del", 9, 300)).andExpect(status().isOk());

        mvc.perform(release("res.del", 9)).andExpect(status().isNoContent());
        mvc.perform(release("res.del", 9)).andExpect(status().isNoContent());

        mvc.perform(get("/api/wallet").header(UserHeaders.USER_NAME, "res.del"))
                .andExpect(jsonPath("$.reserved").value(0))
                .andExpect(jsonPath("$.available").value(1000));
    }

    private RequestBuilder reserve(String username, long auctionId, long amount) {
        return put("/internal/wallet/reservations").header(UserHeaders.INTERNAL_KEY, internalKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(reservation(username, auctionId, amount));
    }

    private RequestBuilder release(String username, long auctionId) {
        return delete("/internal/wallet/reservations").header(UserHeaders.INTERNAL_KEY, internalKey)
                .param("username", username)
                .param("auctionId", String.valueOf(auctionId));
    }

    private static String reservation(String username, long auctionId, long amount) {
        return """
                {"username":"%s","auctionId":%d,"amount":%d}
                """.formatted(username, auctionId, amount);
    }
}
