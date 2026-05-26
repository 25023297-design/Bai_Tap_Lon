package com.auction.pattern;

import com.auction.model.Auction;
import com.auction.model.user.Bidder;
import com.auction.model.user.User;

/**
 * AutoBidObserver – Observer pattern chạy hoàn toàn trên server.
 *
 * Mỗi lần bị outbid, observer spawn 1 thread riêng sleep 2 giây
 * rồi mới đặt giá — chuỗi auto-bid hiện từng dòng cách nhau 2s,
 * không bị dồn cùng timestamp.
 */
public class AutoBidObserver implements BidObserver {

    private final AutoBidEntry entry;
    private final Auction      auction;

    public AutoBidObserver(AutoBidEntry entry, Auction auction) {
        this.entry   = entry;
        this.auction = auction;
    }

    @Override
    public void onNewBid(String auctionId, String newBidderId, double newPrice) {
        // 1. Bỏ qua nếu entry đã bị hủy
        if (!entry.isActive()) return;

        // 2. Bỏ qua nếu chính mình vừa bid → tránh tự trigger
        if (newBidderId.equals(entry.getBidderId())) return;

        // 3. Đã là leader → không cần bid thêm
        if (entry.getBidderId().equals(auction.getCurrentLeaderId())) return;

        // 4. Spawn thread riêng để delay 2s rồi mới bid
        //    → không block notify chain của các observer khác
        //    → mỗi auto-bid nhảy lên bảng cách nhau 2 giây
        Thread.ofVirtual().start(() -> {
            try { Thread.sleep(2000); } catch (InterruptedException ignored) {}

            // Sau sleep kiểm tra lại: phiên có thể đã kết thúc
            if (!entry.isActive()) return;
            if (entry.getBidderId().equals(auction.getCurrentLeaderId())) return;

            // Tính giá tại thời điểm thực sự đặt (sau 2s giá có thể đã thay đổi)
            double nextBid = auction.getCurrentHighestBid() + entry.getIncrement();

            if (nextBid > entry.getMaxBid()) {
                System.out.printf("[AutoBid-Server] %s đạt giá tối đa %.0f — dừng.%n",
                        entry.getBidderId(), entry.getMaxBid());
                entry.deactivate();
                auction.removeObserver(this);
                return;
            }

            User user = AuctionManager.getInstance().findUserById(entry.getBidderId());
            if (!(user instanceof Bidder bidder)) return;

            System.out.printf("[AutoBid-Server] %s tự động đặt %.0f (max=%.0f)%n",
                    entry.getBidderId(), nextBid, entry.getMaxBid());
            boolean ok = auction.placeBidInternal(entry.getBidderId(), nextBid, bidder, true);
            if (!ok) {
                entry.deactivate();
                auction.removeObserver(this);
            }
        });
    }

    public AutoBidEntry getEntry() { return entry; }
}
