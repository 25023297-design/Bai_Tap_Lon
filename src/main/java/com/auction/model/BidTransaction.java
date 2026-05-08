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

    // Getter cho auctionId (THÊM MỚI - giải quyết lỗi)
    public String getAuctionId() {
        return auctionId;
    }

    // Getter cho bidderId
    public String getBidderId() {
        return bidderId;
    }

    // Getter cho amount
    public double getAmount() {
        return amount;
    }

    // Getter cho status
    public BidStatus getStatus() {
        return status;
    }

    // Getter cho bidTime
    public LocalDateTime getBidTime() {
        return bidTime;
    }

    // Setter cho status
    public void setStatus(BidStatus status) {
        this.status = status;
    }

    // Optional: Thêm setter cho auctionId nếu cần
    public void setAuctionId(String auctionId) {
        this.auctionId = auctionId;
    }

    // Optional: Thêm setter cho bidderId nếu cần
    public void setBidderId(String bidderId) {
        this.bidderId = bidderId;
    }

    // Optional: Thêm setter cho amount nếu cần
    public void setAmount(double amount) {
        this.amount = amount;
    }

    // Optional: Thêm toString method cho dễ debug
    @Override
    public String toString() {
        return String.format("BidTransaction{auctionId='%s', bidderId='%s', amount=%.0f, status=%s, bidTime=%s}",
                auctionId, bidderId, amount, status, bidTime);
    }
}