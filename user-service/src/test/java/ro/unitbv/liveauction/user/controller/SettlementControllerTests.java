package ro.unitbv.liveauction.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** POST /internal/wallet/settlements end to end, on H2 (profile "test"). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SettlementControllerTests {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Value("${app.internal-api-key}")
    String internalKey;

    @Test
    void winnerPaysSellerIsPaidAndTheOtherReservationsAreReleased() throws Exception {
        TestRequests.register(mvc, "st.seller");
        TestRequests.register(mvc, "st.winner");
        TestRequests.register(mvc, "st.loser");
        reserve("st.loser", 501, 170);
        reserve("st.winner", 501, 180);
        reserve("st.winner", 502, 50);                   // another auction: must stay reserved

        settle("""
                {"auctionId":501,"winnerUsername":"st.winner","sellerUsername":"st.seller","amount":180}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.auctionId").value(501))
                .andExpect(jsonPath("$.alreadySettled").value(false));

        expectWallet("st.winner", 820, 50);
        expectWallet("st.loser", 1000, 0);
        expectWallet("st.seller", 1180, 0);
        mvc.perform(get("/api/wallet/transactions").header(UserHeaders.USER_NAME, "st.winner"))
                .andExpect(jsonPath("$.content[0].type").value("PAYMENT"))
                .andExpect(jsonPath("$.content[0].amount").value(180))
                .andExpect(jsonPath("$.content[0].auctionId").value(501));
        mvc.perform(get("/api/wallet/transactions").header(UserHeaders.USER_NAME, "st.seller"))
                .andExpect(jsonPath("$.content[0].type").value("PAYOUT"))
                .andExpect(jsonPath("$.content[0].auctionId").value(501));
        assertThat(jdbc.queryForObject(
                "select count(*) from wallet_reservations where auction_id = 501", Integer.class)).isZero();
    }

    @Test
    void theSecondCallForTheSameAuctionMovesNoMoney() throws Exception {
        TestRequests.register(mvc, "st2.seller");
        TestRequests.register(mvc, "st2.winner");
        reserve("st2.winner", 601, 300);
        String body = """
                {"auctionId":601,"winnerUsername":"st2.winner","sellerUsername":"st2.seller","amount":300}""";

        settle(body).andExpect(jsonPath("$.alreadySettled").value(false));
        settle(body).andExpect(status().isOk()).andExpect(jsonPath("$.alreadySettled").value(true));

        expectWallet("st2.winner", 700, 0);
        expectWallet("st2.seller", 1300, 0);
    }

    @Test
    void anAuctionWithoutBidsMovesNoMoney() throws Exception {
        TestRequests.register(mvc, "st3.seller");
        String body = """
                {"auctionId":701,"winnerUsername":null,"sellerUsername":"st3.seller","amount":null}""";

        settle(body).andExpect(status().isOk()).andExpect(jsonPath("$.alreadySettled").value(false));
        settle(body).andExpect(jsonPath("$.alreadySettled").value(true));

        expectWallet("st3.seller", 1000, 0);
        assertThat(jdbc.queryForObject(
                "select count(*) from wallet_settlements where auction_id = 701", Integer.class)).isEqualTo(1);
    }

    @Test
    void winnerWithoutAmountIs400() throws Exception {
        settle("""
                {"auctionId":801,"winnerUsername":"ana.pop","sellerUsername":"ion","amount":null}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void unknownSellerIs404AndNothingIsWritten() throws Exception {
        settle("""
                {"auctionId":901,"winnerUsername":null,"sellerUsername":"ghost.seller","amount":null}""")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        assertThat(jdbc.queryForObject(
                "select count(*) from wallet_settlements where auction_id = 901", Integer.class)).isZero();
    }

    private ResultActions settle(String json) throws Exception {
        return mvc.perform(post("/internal/wallet/settlements").header(UserHeaders.INTERNAL_KEY, internalKey)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void reserve(String username, long auctionId, long amount) throws Exception {
        mvc.perform(put("/internal/wallet/reservations").header(UserHeaders.INTERNAL_KEY, internalKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","auctionId":%d,"amount":%d}""".formatted(username, auctionId, amount)))
                .andExpect(status().isOk());
    }

    private void expectWallet(String username, long balance, long reserved) throws Exception {
        mvc.perform(get("/api/wallet").header(UserHeaders.USER_NAME, username))
                .andExpect(jsonPath("$.balance").value(balance))
                .andExpect(jsonPath("$.reserved").value(reserved))
                .andExpect(jsonPath("$.available").value(balance - reserved));
    }
}
