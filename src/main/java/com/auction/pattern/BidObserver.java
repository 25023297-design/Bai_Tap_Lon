package com.auction.pattern;

/**
 * BidObserver – Interface Observer pattern.
 *
 * Bất kỳ class nào muốn nhận thông báo khi có bid mới
 * trong một phiên đấu giá đều phải implement interface này.
 *
 * Đăng ký: auction.addObserver(observer)
 * Hủy:     auction.removeObserver(observer)
 */
public interface BidObserver {

    /**
     * Được gọi tự động khi có bid mới trong phiên.
     *
     * @param auctionId   ID phiên đấu giá
     * @param newBidderId ID người vừa đặt giá
     * @param newPrice    Giá mới nhất của phiên
     */
    void onNewBid(String auctionId, String newBidderId, double newPrice);
}