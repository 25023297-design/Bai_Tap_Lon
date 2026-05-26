package com.auction.pattern;

/**
 * AutoBidEntry – lưu thông tin một auto-bid đã đăng ký.
 *
 * Immutable ngoại trừ active flag.
 * registeredAt dùng để ưu tiên: đăng ký trước → ưu tiên hơn khi tie.
 */
public class AutoBidEntry {

    private final String bidderId;
    private final String auctionId;
    private final double maxBid;
    private final double increment;
    private final long   registeredAt; // System.nanoTime() lúc đăng ký
    private volatile boolean active = true;

    public AutoBidEntry(String bidderId, String auctionId, double maxBid, double increment) {
        this.bidderId     = bidderId;
        this.auctionId    = auctionId;
        this.maxBid       = maxBid;
        this.increment    = increment;
        this.registeredAt = System.nanoTime();
    }

    public String  getBidderId()     { return bidderId; }
    public String  getAuctionId()    { return auctionId; }
    public double  getMaxBid()       { return maxBid; }
    public double  getIncrement()    { return increment; }
    public long    getRegisteredAt() { return registeredAt; }
    public boolean isActive()        { return active; }
    public void    deactivate()      { this.active = false; }
}
