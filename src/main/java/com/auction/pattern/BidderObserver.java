package com.auction.pattern;

// Vi du: mot Bidder dang xem phien
// Khi co bid moi → he thong tu goi onNewBid() de thong bao
public class BidderObserver implements BidObserver {

    private String bidderName; // ten nguoi dang xem

    public BidderObserver(String bidderName) {
        this.bidderName = bidderName;
    }

    @Override
    public void onNewBid(String auctionId, String bidderId, double newPrice) {
        System.out.println("[Thong bao → " + bidderName + "] "
                + "Phien " + auctionId
                + " co gia moi: " + newPrice + " VND"
                + " boi " + bidderId);
    }
}
