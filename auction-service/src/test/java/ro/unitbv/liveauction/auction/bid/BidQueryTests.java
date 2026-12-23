package ro.unitbv.liveauction.auction.bid;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The read endpoints of /api/bids/** over the real JPA mapping (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BidQueryTests {

    private static final Instant T0 = Instant.parse("2026-11-20T18:59:41.200Z");

    @Autowired MockMvc mvc;
    @Autowired BidRepository bids;

    @BeforeEach
    void setUp() {
        bids.deleteAll();
        bids.save(new Bid(42L, "ana.pop", 150, T0));
        bids.save(new Bid(42L, "dan.ionescu", 160, T0.plusSeconds(1)));
        bids.save(new Bid(42L, "ana.pop", 170, T0.plusSeconds(1)));   // same instant: the id decides
        bids.save(new Bid(43L, "ana.pop", 900, T0.plusSeconds(2)));
    }

    @Test
    void historyListsTheBidsOfTheAuctionNewestFirst() throws Exception {
        mvc.perform(get("/api/bids/auction/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].bidId").isNumber())
                .andExpect(jsonPath("$.content[0].amount").value(170))
                .andExpect(jsonPath("$.content[0].bidderUsername").value("ana.pop"))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-11-20T18:59:42.200Z"))
                .andExpect(jsonPath("$.content[0].length()").value(4))
                .andExpect(jsonPath("$.content[1].amount").value(160))
                .andExpect(jsonPath("$.content[2].amount").value(150))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(1));
    }

    @Test
    void historyIsPagedAndIgnoresTheSortOfTheClient() throws Exception {
        mvc.perform(get("/api/bids/auction/42?page=1&size=2&sort=amount,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].amount").value(150))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void pageSizeIsCappedAt50() throws Exception {
        mvc.perform(get("/api/bids/auction/42?size=500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(50));
    }

    @Test
    void auctionWithoutBidsHasAnEmptyHistory() throws Exception {
        mvc.perform(get("/api/bids/auction/999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void mineListsOnlyTheBidsOfTheCallerNewestFirst() throws Exception {
        mvc.perform(get("/api/bids/mine").header(BidController.USER_NAME, "ana.pop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].bidId").isNumber())
                .andExpect(jsonPath("$.content[0].auctionId").value(43))
                .andExpect(jsonPath("$.content[0].amount").value(900))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-11-20T18:59:43.200Z"))
                .andExpect(jsonPath("$.content[0].length()").value(4))
                .andExpect(jsonPath("$.content[1].amount").value(170))
                .andExpect(jsonPath("$.content[2].amount").value(150))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }
}
