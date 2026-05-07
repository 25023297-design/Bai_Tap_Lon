package com.auction.model;

import java.io.Serializable;

public class BidTransaction implements Serializable {
    public enum BidStatus {
        ACTIVE,
        OUTBID,
        WON,
        CANCELLED
    }

    private String bidderId;
    private String auctionId;
    private double amount;
    private BidStatus status;

    public BidTransaction(String bidderId, String auctionId, double amount) {
        super();
        this.bidderId  = bidderId;
        this.auctionId = auctionId;
        this.amount    = amount;
        this.status    = BidStatus.ACTIVE;
    }

    public String getInfo() {
        return "Nguoi dat: " + bidderId
                + " | Gia: " + amount + " VND"
                + " | " + status;
    }

    public String getBidderId()  { return bidderId; }
    public String getAuctionId() { return auctionId; }
    public double getAmount()    { return amount; }
    public BidStatus getStatus() { return status; }

    public void setStatus(BidStatus status) { this.status = status; }
}
