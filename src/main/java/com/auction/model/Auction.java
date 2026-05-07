package com.auction.model;
import com.auction.pattern.BidObserver;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Auction {

    public enum AuctionStatus {
        OPEN,
        RUNNING,
        FINISHED,
        PAID,
        CANCELLED
    }

    private String id;
    private String itemId;
    private String sellerId;
    private String currentLeaderId;
    private double currentPrice;
    private double currentHighestBid;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private AuctionStatus status;
    private List<BidTransaction> bidHistory;
    // Danh sach nguoi dang xem phien nay
    private List<BidObserver> observers = new ArrayList<>();
    public double getCurrentPrice() {
        return currentPrice;
    }

    public Auction(String itemId, String sellerId,
                   LocalDateTime startTime, LocalDateTime endTime,
                   double startingPrice) {
        this.currentPrice = startingPrice;
        this.id               = UUID.randomUUID().toString().substring(0, 8);
        this.itemId           = itemId;
        this.sellerId         = sellerId;
        this.startTime        = startTime;
        this.endTime          = endTime;
        this.currentHighestBid = startingPrice;
        this.status           = AuctionStatus.OPEN;
        this.bidHistory       = new ArrayList<>();
    }

    public synchronized boolean placeBid(String bidderId, double amount) {
        if (status != AuctionStatus.RUNNING) {
            System.out.println("Loi: Phien khong dang chay! Trang thai: " + status);
            return false;
        }
        if (LocalDateTime.now().isAfter(endTime)) {
            System.out.println("Loi: Phien da het thoi gian!");
            return false;
        }
        if (amount <= currentHighestBid) {
            System.out.println("Loi: Gia phai cao hon " + currentHighestBid + " VND");
            return false;
        }

        for (BidTransaction bid : bidHistory) {
            if (bid.getStatus() == BidTransaction.BidStatus.ACTIVE) {
                bid.setStatus(BidTransaction.BidStatus.OUTBID);
            }
        }

        BidTransaction newBid = new BidTransaction(bidderId, id, amount);
        bidHistory.add(newBid);
        currentLeaderId   = bidderId;
        currentHighestBid = amount;
        currentPrice      = amount;

        System.out.println("Dat gia thanh cong!");
        System.out.println("Dan dau: " + bidderId + " | Gia: " + amount + " VND");
        // ANTI-SNIPING: neu bid trong 30 giay cuoi → gia han them 60 giay
        long secondsLeft = java.time.Duration.between(
                LocalDateTime.now(), endTime).getSeconds();

        if (secondsLeft <= 30) {
            endTime = endTime.plusSeconds(60);
            System.out.println("Anti-sniping! Gia han them 60 giay → Ket thuc luc: " + endTime);
        }
        //Thong bao toi tat ca nguoi dang xem
        notifyObservers(bidderId, amount);
        return true;
    }

    public void finish() {
        if (status != AuctionStatus.RUNNING) {
            System.out.println("Phien chua chay!");
            return;
        }
        // Kiểm tra có người đặt giá chưa TRƯỚC khi đổi trạng thái
        if (currentLeaderId != null) {
            status = AuctionStatus.FINISHED;
            for (BidTransaction bid : bidHistory) {
                if (bid.getStatus() == BidTransaction.BidStatus.ACTIVE) {
                    bid.setStatus(BidTransaction.BidStatus.WON);
                }
            }
            System.out.println("Nguoi thang: " + currentLeaderId);
            System.out.println("Gia cuoi: " + currentHighestBid + " VND");
        } else {
            status = AuctionStatus.CANCELLED;
            System.out.println("Khong co ai dat gia → CANCELLED");
        }
    }

    public void printBidHistory() {
        System.out.println("===== LICH SU =====");
        if (bidHistory.isEmpty()) {
            System.out.println("Chua co ai dat gia.");
            return;
        }
        for (int i = 0; i < bidHistory.size(); i++) {
            System.out.println((i + 1) + ". " + bidHistory.get(i).getInfo());
        }
    }

    public String getId()                { return id; }
    public String getItemId()            { return itemId; }
    public String getSellerId()          { return sellerId; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getCurrentLeaderId()   { return currentLeaderId; }
    public double getCurrentHighestBid() { return currentHighestBid; }
    public AuctionStatus getStatus()     { return status; }
    public List<BidTransaction> getBidHistory() { return bidHistory; }

    public void setStatus(AuctionStatus status) { this.status = status; }
    // Dang ky nhan thong bao
    public void addObserver(BidObserver observer) {
        observers.add(observer);
        System.out.println("Co nguoi bat dau theo doi phien " + id);
    }

    // Huy theo doi
    public void removeObserver(BidObserver observer) {
        observers.remove(observer);
    }

    // Gui thong bao den TAT CA nguoi dang xem
    private void notifyObservers(String bidderId, double newPrice) {
        for (BidObserver observer : observers) {
            observer.onNewBid(id, bidderId, newPrice);
        }
    }
}
