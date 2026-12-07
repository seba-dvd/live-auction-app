package ro.unitbv.liveauction.auction;

import org.springframework.boot.SpringApplication;

/**
 * Runs the service against a throw-away MySQL container (no Docker Compose needed): run this class from IntelliJ.
 */
public class TestAuctionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(AuctionServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
