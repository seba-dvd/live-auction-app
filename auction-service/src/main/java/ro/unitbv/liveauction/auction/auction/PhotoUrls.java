package ro.unitbv.liveauction.auction.auction;

/** The public address of a photo (docs/api-contracts.md §6.3). */
final class PhotoUrls {

    private static final String PREFIX = "/api/auctions/photos/";

    static String of(AuctionPhoto photo) {
        return PREFIX + photo.getFilename();
    }

    private PhotoUrls() { }
}
