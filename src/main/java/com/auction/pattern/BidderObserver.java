package com.auction.pattern;

// Đây là ví dụ: một Bidder đang xem phiên
// Khi có bid mới → hệ thống tự gọi onNewBid() để thông báo
public class BidderObserver implements BidObserver {

    private String bidderName; // tên người đang xem

    public BidderObserver(String bidderName) {
        this.bidderName = bidderName;
    }

    @Override
    public void onNewBid(String auctionId, String bidderId, double newPrice) {
        System.out.println("[Thông báo → " + bidderName + "] "
                + "Phiên " + auctionId
                + " có giá mới: " + newPrice + " VNĐ"
                + " bởi " + bidderId);
    }
}
