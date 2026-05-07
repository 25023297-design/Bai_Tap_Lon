package com.auction.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class BidTransaction implements Serializable {
    public enum BidStatus { ACTIVE, OUTBID, WON, CANCELLED }

    private String bidderId;
    private String auctionId;
    private double amount;
    private BidStatus status;
    private LocalDateTime bidTime; // Thêm mới

    public BidTransaction(String bidderId, String auctionId, double amount) {
        this.bidderId = bidderId;
        this.auctionId = auctionId;
        this.amount = amount;
        this.status = BidStatus.ACTIVE;
        this.bidTime = LocalDateTime.now(); // Tự động đóng dấu thời gian
    }

    public String getInfo() {
        return String.format("[%s] %s: %.0f VND (%s)", bidTime, bidderId, amount, status);
    }

    // Các Getter cũ giữ nguyên cho Test
    public String getBidderId() { return bidderId; }
    public double getAmount() { return amount; }
    public BidStatus getStatus() { return status; }
    public LocalDateTime getBidTime() { return bidTime; }
    public void setStatus(BidStatus status) { this.status = status; }
}