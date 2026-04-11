package com.auction.pattern;

// Interface này quy định: ai muốn nhận thông báo bid mới
// thì phải implement method onNewBid()
public interface BidObserver {

    // Được gọi tự động khi có bid mới trong phiên
    void onNewBid(String auctionId, String bidderId, double newPrice);
}