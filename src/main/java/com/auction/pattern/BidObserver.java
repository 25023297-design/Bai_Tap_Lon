package com.auction.pattern;

// Interface nay quy dinh ai muon nhan thong bao bid moi
// thi phai implement method onNewBid()
public interface BidObserver {

    // Duoc goi tu dong khi co bid moi trong phien
    void onNewBid(String auctionId, String bidderId, double newPrice);
}