package com.auction.model;

import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;
import com.auction.pattern.AutoBidObserver;
import com.auction.pattern.BidObserver;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Auction – phiên đấu giá.
 * Extends Entity để thống nhất với thiết kế OOP (kế thừa, đóng gói).
 * ID được quản lý bởi Entity (UUID 8 ký tự).
 */
public class Auction extends Entity {
    public enum AuctionStatus { OPEN, RUNNING, FINISHED, PAID, CANCELLED }

    private String itemId;
    private String sellerId;
    private String currentLeaderId;
    private double currentPrice;
    private double currentHighestBid;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private AuctionStatus status;
    private List<BidTransaction> bidHistory;
    private Bidder currentLeader;
    private transient List<BidObserver> observers = new ArrayList<>();

    public Auction(String itemId, String sellerId,
                   LocalDateTime startTime, LocalDateTime endTime,
                   double startingPrice) {
        super(); // Entity sinh UUID
        this.itemId            = itemId;
        this.sellerId          = sellerId;
        this.startTime         = startTime;
        this.endTime           = endTime;
        this.currentPrice      = startingPrice;
        this.currentHighestBid = startingPrice;
        this.status            = AuctionStatus.OPEN;
        this.bidHistory        = new ArrayList<>();
    }

    @Override
    public String getInfo() {
        return "[Auction " + getId() + "] Item:" + itemId
                + " | " + status + " | Giá: " + (long) currentHighestBid;
    }

    public synchronized boolean placeBid(String bidderId, double amount, User user) {
        return placeBidInternal(bidderId, amount, user, false);
    }

    public synchronized boolean placeBidInternal(String bidderId, double amount, User user, boolean isAutoBid) {
        if (status != AuctionStatus.RUNNING) {
            System.out.println("Lỗi: Phiên không đang chạy! Trạng thái: " + status);
            return false;
        }
        if (LocalDateTime.now().isAfter(endTime)) {
            System.out.println("Lỗi: Phiên đã hết thời gian!");
            return false;
        }

        Item item = AuctionManager.getInstance().findItemById(this.itemId);
        if (item != null && !item.isValidBid(amount)) {
            System.out.println("Lỗi: Giá không hợp lệ theo quy tắc sản phẩm!");
            return false;
        }
        if (amount <= currentHighestBid) {
            System.out.println("Lỗi: Giá phải cao hơn " + currentHighestBid + " VND");
            return false;
        }
        if (!(user instanceof Bidder)) {
            System.out.println("Lỗi: Chỉ Bidder mới có thể đặt giá!");
            return false;
        }
        if (bidderId.equals(this.sellerId)) {
            System.out.println("Lỗi: Seller không thể đặt giá phiên của mình!");
            return false;
        }
        if (!user.isActive()) {
            System.out.println("Lỗi: Tài khoản bị khóa!");
            return false;
        }

        Bidder newBidder = (Bidder) user;
        if (!newBidder.pay(amount)) {
            System.out.println("Lỗi: Số dư không đủ!");
            return false;
        }

        if (currentLeader != null) {
            currentLeader.refund(currentHighestBid);
            AuctionManager.getInstance().persistBalance(currentLeader);
        }

        for (BidTransaction bid : bidHistory) {
            if (bid.getStatus() == BidTransaction.BidStatus.ACTIVE)
                bid.setStatus(BidTransaction.BidStatus.OUTBID);
        }

        BidTransaction newBid = new BidTransaction(bidderId, getId(), amount);
        bidHistory.add(newBid);

        this.currentLeaderId   = bidderId;
        this.currentLeader     = newBidder;
        this.currentHighestBid = amount;
        this.currentPrice      = amount;

        // Anti-sniping: gia hạn 60 giây nếu bid trong 30 giây cuối
        long secondsLeft = java.time.Duration.between(LocalDateTime.now(), endTime).getSeconds();
        if (secondsLeft <= 30) {
            endTime = endTime.plusSeconds(60);
            System.out.println("⏰ Anti-sniping! Gia hạn thêm 60 giây → " + endTime);
        }

        notifyObservers(bidderId, amount);


        AuctionManager.getInstance().saveAuction(this);
        AuctionManager.getInstance().saveBid(newBid);
        AuctionManager.getInstance().persistBalance(newBidder);

        return true;
    }

    public synchronized void finish(Item item, Seller seller) {
        if (this.status != AuctionStatus.RUNNING) return;

        if (currentLeaderId != null) {
            this.status = AuctionStatus.FINISHED;
            for (BidTransaction bid : bidHistory) {
                if (bid.getStatus() == BidTransaction.BidStatus.ACTIVE)
                    bid.setStatus(BidTransaction.BidStatus.WON);
            }
            if (item   != null) item.setStatus(Item.ItemStatus.SOLD);
            if (seller != null) {
                seller.receivePayment(this.currentHighestBid);
                AuctionManager.getInstance().persistSeller(seller);
            }
        } else {
            this.status = AuctionStatus.CANCELLED;
            if (item != null) item.setStatus(Item.ItemStatus.ACTIVE);
        }

        AuctionManager.getInstance().saveAuction(this);
        if (item != null) AuctionManager.getInstance().saveItem(item);
    }




    // ── Observer pattern ─────────────────────────────────────────────────
    public void addObserver(BidObserver observer) {
        if (observers == null) observers = new ArrayList<>();
        observers.add(observer);
    }

    public void removeObserver(BidObserver observer) {
        if (observers != null) observers.remove(observer);
    }

    private void notifyObservers(String bidderId, double newPrice) {
        if (observers == null) return;
        // Snapshot + sort: AutoBidObserver đăng ký trước được xử lý trước (ưu tiên thời gian)
        // Observer thường (BidderObserver) không có registeredAt → giữ nguyên thứ tự
        List<BidObserver> sorted = new java.util.ArrayList<>(observers);
        sorted.sort((a, b) -> {
            long tA = (a instanceof AutoBidObserver ao) ? ao.getEntry().getRegisteredAt() : Long.MAX_VALUE;
            long tB = (b instanceof AutoBidObserver bo) ? bo.getEntry().getRegisteredAt() : Long.MAX_VALUE;
            return Long.compare(tA, tB);
        });
        for (BidObserver o : sorted) o.onNewBid(getId(), bidderId, newPrice);
    }

    // ── Getters ──────────────────────────────────────────────────────────
    public String getItemId()            { return itemId; }
    public String getSellerId()          { return sellerId; }
    public String getCurrentLeaderId()   { return currentLeaderId; }
    public double getCurrentPrice()      { return currentPrice; }
    public double getCurrentHighestBid() { return currentHighestBid; }
    public LocalDateTime getStartTime()  { return startTime; }
    public LocalDateTime getEndTime()    { return endTime; }
    public AuctionStatus getStatus()     { return status; }
    public List<BidTransaction> getBidHistory() { return bidHistory; }

    // ── Setters (dùng cho DB restore) ────────────────────────────────────
    public void setStatus(AuctionStatus status)         { this.status = status; }
    public void setCurrentLeaderId(String id)           { this.currentLeaderId = id; }
    public void setCurrentHighestBid(double bid)        { this.currentHighestBid = bid; this.currentPrice = bid; }
    public void setEndTime(LocalDateTime endTime)       { this.endTime = endTime; }
}