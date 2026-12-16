package ro.unitbv.liveauction.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** /api/wallet/** with the X-User-Name header that the api-gateway adds. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WalletControllerTests {

    @Autowired MockMvc mvc;

    @Test
    void newWalletHasTheSignupBonus() throws Exception {
        TestRequests.register(mvc, "w.new");

        mvc.perform(get("/api/wallet").header(UserHeaders.USER_NAME, "w.new"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000))
                .andExpect(jsonPath("$.reserved").value(0))
                .andExpect(jsonPath("$.available").value(1000));
    }

    @Test
    void topUpAddsCoinsAndTheTransactionsAreNewestFirst() throws Exception {
        TestRequests.register(mvc, "w.top");

        mvc.perform(topUp("w.top", 500))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500))
                .andExpect(jsonPath("$.available").value(1500));

        mvc.perform(get("/api/wallet/transactions").header(UserHeaders.USER_NAME, "w.top"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("TOP_UP"))
                .andExpect(jsonPath("$.content[0].amount").value(500))
                .andExpect(jsonPath("$.content[0].auctionId").isEmpty())
                .andExpect(jsonPath("$.content[1].type").value("SIGNUP_BONUS"))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(1));
    }

    @Test
    void pageSizeIsCappedAt50() throws Exception {
        TestRequests.register(mvc, "w.page");

        mvc.perform(get("/api/wallet/transactions?size=500").header(UserHeaders.USER_NAME, "w.page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(50));
    }

    @Test
    void topUpOutside1To10000Is400() throws Exception {
        TestRequests.register(mvc, "w.bad");

        mvc.perform(topUp("w.bad", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("amount"));
        mvc.perform(topUp("w.bad", 10_001))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(topUp("w.bad", 10_000)).andExpect(status().isOk());
    }

    @Test
    void unknownUserIs404() throws Exception {
        mvc.perform(get("/api/wallet").header(UserHeaders.USER_NAME, "ghost.wallet"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        mvc.perform(topUp("ghost.wallet", 10))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void walletWithoutTheGatewayHeaderIs401() throws Exception {
        mvc.perform(get("/api/wallet"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private static org.springframework.test.web.servlet.RequestBuilder topUp(String username, long amount) {
        return post("/api/wallet/top-up").header(UserHeaders.USER_NAME, username)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":" + amount + "}");
    }
}
