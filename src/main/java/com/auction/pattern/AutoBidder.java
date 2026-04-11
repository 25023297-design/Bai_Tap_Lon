package com.auction.pattern;

import com.auction.model.Auction;

// Auto-Bidding: tự động đặt giá thay người dùng
// khi có người khác vượt qua, hệ thống tự đặt lại
public class AutoBidder implements BidObserver {

    private String bidderId;   // id người dùng
    private String bidderName; // tên hiển thị
    private double maxBid;     // giá tối đa không vượt quá
    private double increment;  // mỗi lần tự động tăng thêm bao nhiêu
    private Auction auction;   // phiên đang theo dõi

    public AutoBidder(String bidderId, String bidderName,
                      double maxBid, double increment, Auction auction) {
        this.bidderId   = bidderId;
        this.bidderName = bidderName;
        this.maxBid     = maxBid;
        this.increment  = increment;
        this.auction    = auction;
    }

    @Override
    public void onNewBid(String auctionId, String newBidderId, double newPrice) {

        // Không phản ứng với bid của chính mình
        if (newBidderId.equals(bidderId)) {
            return;
        }

        // Tính giá tự động đặt tiếp
        double autoBidAmount = newPrice + increment;

        // Kiểm tra không vượt quá giá tối đa
        if (autoBidAmount > maxBid) {
            System.out.println("[Auto-Bid → " + bidderName + "] "
                    + "Đã đạt giá tối đa " + maxBid + " VNĐ. Dừng auto-bid.");
            return;
        }

        // Tự động đặt giá
        System.out.println("[Auto-Bid → " + bidderName + "] "
                + "Tự động đặt: " + autoBidAmount + " VNĐ");
        auction.placeBid(bidderId, autoBidAmount);
    }

    public double getMaxBid()    { return maxBid; }
    public double getIncrement() { return increment; }
}
