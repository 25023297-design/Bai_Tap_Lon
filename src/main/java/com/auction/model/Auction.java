package com.auction.model;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;
import com.auction.pattern.BidObserver;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.io.Serializable;

public class Auction implements Serializable {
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
    private Bidder currentLeader;
    // Danh sach nguoi dang xem phien nay
    private transient List<BidObserver> observers = new ArrayList<>();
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

    public synchronized boolean placeBid(String bidderId, double amount, User user) {

        if (status != AuctionStatus.RUNNING) {
            System.out.println("Loi: Phien khong dang chay! Trang thai: " + status);
            return false;
        }

        if (LocalDateTime.now().isAfter(endTime)) {
            System.out.println("Loi: Phien da het thoi gian!");
            return false;
        }
        Item item = AuctionManager.getInstance().findItemById(this.itemId);
        if (item != null) {
            // Gọi isValidBid của Art, Vehicle... để check rule riêng (5%, bước giá 500k)
            if (!item.isValidBid(amount)) {
                System.out.println("Loi: Gia khong hop le theo quy tac san pham!");
                return false;
            }
        }


        if (amount <= currentHighestBid) {
            System.out.println("Loi: Gia phai cao hon " + currentHighestBid + " VND");
            return false;
        }
        if (!(user instanceof Bidder)) {
            System.out.println("Loi: Chi nguoi mua (Bidder) moi co the dat gia!");
            return false;
        }

        if (bidderId.equals(this.sellerId)) {
            System.out.println("Loi: Seller khong the dat gia phien cua minh!");
            return false;
        }

        if (!user.isActive()) {
            System.out.println("Loi: User bi ban khong the dat gia");
            return false; }

        Bidder newBidder = (Bidder) user;

        if (!newBidder.pay(amount)) {
            System.out.println("Loi: So du tai khoan khong du de dat gia!");
            return false;
        }



        if (currentLeader != null) {
            currentLeader.refund(currentHighestBid);
        }


        for (BidTransaction bid : bidHistory) {
            if (bid.getStatus() == BidTransaction.BidStatus.ACTIVE) {
                bid.setStatus(BidTransaction.BidStatus.OUTBID);
            }
        }

        BidTransaction newBid = new BidTransaction(bidderId, id, amount);
        bidHistory.add(newBid);

        this.currentLeaderId = bidderId;
        this.currentLeader = newBidder;
        this.currentHighestBid = amount;
        this.currentPrice = amount;

        System.out.println("Dat gia thanh cong!");
        System.out.println("Dan dau: " + bidderId + " | Gia: " + amount + " VND");

        long secondsLeft = java.time.Duration.between(
                LocalDateTime.now(), endTime).getSeconds();

        if (secondsLeft <= 30) {
            endTime = endTime.plusSeconds(60);
            System.out.println("Anti-sniping! Gia han them 60 giay → Ket thuc luc: " + endTime);
        }

        notifyObservers(bidderId, amount);
        AuctionManager.getInstance().saveData();

        return true;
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
        if (observers == null) {
            observers = new ArrayList<>();
        }
        observers.add(observer);
        System.out.println("Co nguoi bat dau theo doi phien " + id);
    }

    // Huy theo doi
    public void removeObserver(BidObserver observer) {
        if (observers != null) {
            observers.remove(observer);
        }
    }

    // Gui thong bao den TAT CA nguoi dang xem
    private void notifyObservers(String bidderId, double newPrice) {
        if (observers == null) {
            return;
        }
        for (BidObserver observer : observers) {
            observer.onNewBid(id, bidderId, newPrice);
        }
    }
    public synchronized void finish(Item item, Seller seller) {
        if (this.status != AuctionStatus.RUNNING) {
            System.out.println("Phien chua chay hoac da ket thuc!");
            return;
        }
        if (item == null || !item.getId().equals(this.itemId)){
            System.out.println("Loi: Doi tuong item khong hop le hoac khong khop ID: " + this.itemId);
        }
        if (seller == null || !seller.getUsername().equals(this.sellerId)){
            System.out.println("Loi : Doi tuong Seller khong hop le hoac khong phai chu so huu phien nay");
        }

        if (currentLeaderId != null) {
            this.status = AuctionStatus.FINISHED;

            for (BidTransaction bid : bidHistory) {
                if (bid.getStatus() == BidTransaction.BidStatus.ACTIVE) {
                    bid.setStatus(BidTransaction.BidStatus.WON);
                }
            }

            if (item != null) {
                item.setStatus(Item.itemStatus.SOLD);
                System.out.println("Item " + item.getId() + " da duoc danh dau la SOLD.");
            }

            // Lưu ý: Tiền của Bidder đã bị trừ/tạm giữ ở hàm placeBid() như hướng dẫn trước
            if (seller != null) {
                seller.receivePayment(this.currentHighestBid);
                System.out.println("Da chuyen " + currentHighestBid + " VND cho Seller: " + seller.getUsername());
            }

            System.out.println("Ket thuc: " + currentLeaderId + " thang voi gia " + currentHighestBid);
            AuctionManager.getInstance().saveData();

        } else {
            // Không có người mua
            this.status = AuctionStatus.CANCELLED;
            if (item != null) {
                item.setStatus(Item.itemStatus.ACTIVE); // Trả lại trạng lời để có thể đấu giá lại
            }
            System.out.println("Khong co ai dat gia -> Phien bi huy.");
            AuctionManager.getInstance().saveData();
        }
    }
}
