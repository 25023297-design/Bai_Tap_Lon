package com.auction.pattern;

import com.auction.model.Auction;
import com.auction.model.user.Bidder;

// Auto-Bidding: tu dong dat gia thay nguoi dung
// khi có nguoi khac vuot qua, he thong tu dat lai
public class AutoBidder implements BidObserver {

    private String bidderId;   // id nguoi dung
    private String bidderName; // ten hien thi
    private double maxBid;     // gia toi da khong duoc vuot qua
    private double increment;  // moi lan tu dong tang them bao nhieu
    private Auction auction;   // phien dang theo doi
    private Bidder bidderObject;

    public AutoBidder(String bidderId, String bidderName,
                      double maxBid, double increment, Auction auction, Bidder bidderObject) {
        this.bidderId   = bidderId;
        this.bidderName = bidderName;
        this.maxBid     = maxBid;
        this.increment  = increment;
        this.auction    = auction;
        this.bidderObject = bidderObject;
    }

    @Override
    public void onNewBid(String auctionId, String newBidderId, double newPrice) {

        // Khong phan ung voi bid cua chinh minh
        if (newBidderId.equals(bidderId)) {
            return;
        }

        // Tinh gia tu dong dat tiep
        double autoBidAmount = newPrice + increment;

        // Kiem tra khong vuot gia toi da
        if (autoBidAmount > maxBid) {
            System.out.println("[Auto-Bid → " + bidderName + "] "
                    + "Da dat gia toi da " + maxBid + " VND. Dung auto-bid.");
            return;
        }

        System.out.println("[Auto-Bid → " + bidderName + "] "
                + "Tu dong dat: " + autoBidAmount + " VND");
        auction.placeBid(bidderId, autoBidAmount, bidderObject);
    }

    public double getMaxBid()    { return maxBid; }
    public double getIncrement() { return increment; }
}
