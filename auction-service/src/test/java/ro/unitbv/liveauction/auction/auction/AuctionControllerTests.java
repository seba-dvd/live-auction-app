package ro.unitbv.liveauction.auction.auction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** POST /api/auctions and GET /api/auctions/mine over the real JPA mapping (H2), with a fixed clock. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuctionControllerTests {

    private static final Instant NOW = Instant.parse("2026-12-10T18:00:00Z");

    @Autowired MockMvc mvc;
    @Autowired AuctionRepository auctions;
    @TestBean Clock clock;

    static Clock clock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }

    @BeforeEach
    void setUp() {
        auctions.deleteAll();
    }

    @Test
    void createAnswers201WithLocationAndDetails() throws Exception {
        create("ion.vanzatorul", "Aparat foto", "2026-12-10T19:00:00Z", "2026-12-10T20:00:00Z")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/auctions/" + onlyId()))
                .andExpect(jsonPath("$.id").value(onlyId()))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.sellerUsername").value("ion.vanzatorul"))
                .andExpect(jsonPath("$.currentPrice").value(100))
                .andExpect(jsonPath("$.bidCount").value(0))
                .andExpect(jsonPath("$.mainPhotoUrl").value(nullValue()))
                .andExpect(jsonPath("$.photoUrls").isEmpty())
                .andExpect(jsonPath("$.winnerUsername").value(nullValue()))
                .andExpect(jsonPath("$.serverTime").value("2026-12-10T18:00:00Z"))
                .andExpect(jsonPath("$.length()").value(18));
    }

    @Test
    void invalidTimesAnswer400() throws Exception {
        create("ion.vanzatorul", "Aparat foto", "2026-12-10T19:00:00Z", "2026-12-10T19:00:30Z")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_AUCTION_TIMES"));
        assertThat(auctions.count()).isZero();
    }

    @Test
    void invalidFieldsAreAllListed() throws Exception {
        mvc.perform(post("/api/auctions").header("X-User-Name", "ion.vanzatorul")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"ab\",\"description\":\" \",\"startingPrice\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.containsInAnyOrder(
                        "title", "description", "startingPrice", "minIncrement", "startTime", "endTime")));
    }

    @Test
    void withoutUserNameNothingIsCreatedOrListed() throws Exception {
        mvc.perform(post("/api/auctions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auctions/mine"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void mineListsOnlyTheAuctionsOfTheCallerPaged() throws Exception {
        create("ion.vanzatorul", "Prima", "2026-12-10T19:00:00Z", "2026-12-10T20:00:00Z");
        create("ana.pop", "A altcuiva", "2026-12-10T19:00:00Z", "2026-12-10T20:00:00Z");
        create("ion.vanzatorul", "A doua", "2026-12-10T18:00:00Z", "2026-12-10T21:00:00Z");

        mvc.perform(get("/api/auctions/mine?sort=endTime,asc").header("X-User-Name", "ion.vanzatorul"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Prima"))
                .andExpect(jsonPath("$.content[1].title").value("A doua"))
                .andExpect(jsonPath("$.content[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].length()").value(8))
                .andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(get("/api/auctions/mine?size=500").header("X-User-Name", "ion.vanzatorul"))
                .andExpect(jsonPath("$.page.size").value(50));
        mvc.perform(get("/api/auctions/mine?sort=nothing").header("X-User-Name", "ion.vanzatorul"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    private ResultActions create(String seller, String title, String start, String end) throws Exception {
        return mvc.perform(post("/api/auctions").header("X-User-Name", seller)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"%s","description":"Funcțional","startingPrice":100,"minIncrement":10,
                         "startTime":"%s","endTime":"%s"}""".formatted(title, start, end)));
    }

    private long onlyId() {
        return auctions.findAll().getFirst().getId();
    }
}
