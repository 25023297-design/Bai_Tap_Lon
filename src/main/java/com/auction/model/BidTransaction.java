package com.auction.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class BidTransaction implements Serializable {
    public enum BidStatus { ACTIVE, OUTBID, WON, CANCELLED }

    private String bidderId;
    private String auctionId;
    private double amount;
    private BidStatus status;
    private LocalDateTime bidTime;

    public BidTransaction(String bidderId, String auctionId, double amount) {
        this.bidderId = bidderId;
        this.auctionId = auctionId;
        this.amount = amount;
        this.status = BidStatus.ACTIVE;
        this.bidTime = LocalDateTime.now();
    }

    public String getInfo() {
        return String.format("[%s] %s: %.0f VND (%s)", bidTime, bidderId, amount, status);
    }

    public String getAuctionId() { return auctionId; }
    public String getBidderId()  { return bidderId; }
    public double getAmount()    { return amount; }
    public BidStatus getStatus() { return status; }
    public LocalDateTime getBidTime() { return bidTime; }

    public void setStatus(BidStatus status)         { this.status = status; }
    public void setBidTime(LocalDateTime bidTime)   { this.bidTime = bidTime; }
    public void setAuctionId(String auctionId)      { this.auctionId = auctionId; }
    public void setBidderId(String bidderId)        { this.bidderId = bidderId; }
    public void setAmount(double amount)            { this.amount = amount; }

    @Override
    public String toString() {
        return String.format("BidTransaction{auctionId='%s', bidderId='%s', amount=%.0f, status=%s, bidTime=%s}",
                auctionId, bidderId, amount, status, bidTime);
    }
}
