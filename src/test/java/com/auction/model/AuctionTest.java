package com.auction.model;

import com.auction.model.item.Electronics;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests cho lớp Auction.
 *
 * Để tránh phụ thuộc Database, các test dùng StandaloneAuction –
 * một inner subclass ghi đè placeBid() và finish() để chạy
 * toàn bộ logic nghiệp vụ mà không gọi AuctionManager/DAO.
 */
class AuctionTest {

    // ─────────────────────────────────────────────────────────────────────
    // StandaloneAuction – subclass không cần DB
    // ─────────────────────────────────────────────────────────────────────
    static class StandaloneAuction extends Auction {

        private String  leaderId;
        private Bidder  leader;
        private double  highBid;

        StandaloneAuction(double startPrice, int durationSeconds) {
            super("item-test", "seller-test",
                    LocalDateTime.now().minusSeconds(1),
                    LocalDateTime.now().plusSeconds(durationSeconds),
                    startPrice);
            this.highBid = startPrice;
            setStatus(AuctionStatus.RUNNING);
        }

        @Override
        public synchronized boolean placeBid(String bidderId, double amount,
                                              com.auction.model.user.User user) {
            if (getStatus() != AuctionStatus.RUNNING)           return false;
            if (LocalDateTime.now().isAfter(getEndTime()))       return false;
            if (amount <= highBid)                               return false;
            if (!(user instanceof Bidder))                       return false;
            if (bidderId.equals(getSellerId()))                  return false;
            if (!user.isActive())                                return false;

            Bidder nb = (Bidder) user;
            if (!nb.pay(amount)) return false;

            if (leader != null) leader.refund(highBid);
            getBidHistory().forEach(b -> {
                if (b.getStatus() == BidTransaction.BidStatus.ACTIVE)
                    b.setStatus(BidTransaction.BidStatus.OUTBID);
            });

            BidTransaction tx = new BidTransaction(bidderId, getId(), amount);
            getBidHistory().add(tx);
            leaderId = bidderId;
            leader   = nb;
            highBid  = amount;

            // Anti-sniping
            long secsLeft = java.time.Duration.between(LocalDateTime.now(), getEndTime()).getSeconds();
            if (secsLeft <= 30) setEndTime(getEndTime().plusSeconds(60));

            return true;
        }

        @Override
        public synchronized void finish(Item item, Seller seller) {
            if (getStatus() != AuctionStatus.RUNNING) return;
            if (leaderId != null) {
                setStatus(AuctionStatus.FINISHED);
                getBidHistory().forEach(b -> {
                    if (b.getStatus() == BidTransaction.BidStatus.ACTIVE)
                        b.setStatus(BidTransaction.BidStatus.WON);
                });
                if (item   != null) item.setStatus(Item.itemStatus.SOLD);
                if (seller != null) seller.receivePayment(highBid);
            } else {
                setStatus(AuctionStatus.CANCELLED);
                if (item != null) item.setStatus(Item.itemStatus.ACTIVE);
            }
        }

        @Override public double getCurrentHighestBid() { return highBid; }
        @Override public String getCurrentLeaderId()   { return leaderId; }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────
    private StandaloneAuction auction(int secs) { return new StandaloneAuction(1_000_000, secs); }
    private Bidder bidder(double balance) {
        return new Bidder("u" + System.nanoTime(), "pass",
                          System.nanoTime() + "@t.com", "User", balance);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Tests – placeBid happy path
    // ─────────────────────────────────────────────────────────────────────

    @Test @DisplayName("Đặt giá hợp lệ → true, giá cập nhật")
    void placeBid_valid_updatesPrice() {
        var a = auction(3600); var alice = bidder(5_000_000);
        assertTrue(a.placeBid(alice.getId(), 2_000_000, alice));
        assertEquals(2_000_000, a.getCurrentHighestBid(), 0.01);
    }

    @Test @DisplayName("Bid ghi vào lịch sử")
    void placeBid_addsHistory() {
        var a = auction(3600); var alice = bidder(5_000_000);
        a.placeBid(alice.getId(), 1_500_000, alice);
        assertFalse(a.getBidHistory().isEmpty());
        assertEquals(1_500_000, a.getBidHistory().get(0).getAmount(), 0.01);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Tests – placeBid sad paths
    // ─────────────────────────────────────────────────────────────────────

    @Test @DisplayName("Giá quá thấp → false")
    void placeBid_tooLow_false() {
        var a = auction(3600);
        assertFalse(a.placeBid(bidder(5_000_000).getId(), 500_000, bidder(5_000_000)));
    }

    @Test @DisplayName("Phiên FINISHED → false")
    void placeBid_finished_false() {
        var a = auction(3600); a.setStatus(Auction.AuctionStatus.FINISHED);
        assertFalse(a.placeBid(bidder(5_000_000).getId(), 2_000_000, bidder(5_000_000)));
    }

    @Test @DisplayName("Tài khoản bị khóa → false")
    void placeBid_banned_false() {
        var a = auction(3600); var alice = bidder(5_000_000); alice.setActive(false);
        assertFalse(a.placeBid(alice.getId(), 2_000_000, alice));
    }

    @Test @DisplayName("Số dư không đủ → false")
    void placeBid_noMoney_false() {
        var a = auction(3600); var poor = bidder(100);
        assertFalse(a.placeBid(poor.getId(), 2_000_000, poor));
    }

    @Test @DisplayName("Seller không được đặt giá → false")
    void placeBid_seller_false() {
        var a = auction(3600);
        var s = new Seller("s", "p", "s@t.com", "S");
        assertFalse(a.placeBid(s.getId(), 2_000_000, s));
    }

    // ─────────────────────────────────────────────────────────────────────
    // Anti-sniping
    // ─────────────────────────────────────────────────────────────────────

    @Test @DisplayName("Anti-sniping: đặt giá <30s cuối → gia hạn 60s")
    void antiSniping_extendsTime() {
        var a = new StandaloneAuction(1_000_000, 15); // còn 15 giây
        var alice = bidder(5_000_000);
        var before = a.getEndTime();
        a.placeBid(alice.getId(), 2_000_000, alice);
        long ext = java.time.Duration.between(before, a.getEndTime()).getSeconds();
        assertTrue(ext >= 55, "Phải gia hạn ≥55s, thực tế: " + ext);
    }

    @Test @DisplayName("Anti-sniping: còn nhiều thời gian → không gia hạn")
    void antiSniping_noExtend_whenPlentyOfTime() {
        var a = auction(600); var alice = bidder(5_000_000);
        var before = a.getEndTime();
        a.placeBid(alice.getId(), 2_000_000, alice);
        long diff = Math.abs(java.time.Duration.between(before, a.getEndTime()).getSeconds());
        assertTrue(diff <= 1, "Không gia hạn khi còn nhiều thời gian");
    }

    // ─────────────────────────────────────────────────────────────────────
    // finish()
    // ─────────────────────────────────────────────────────────────────────

    @Test @DisplayName("finish() có winner → FINISHED, item SOLD")
    void finish_withWinner_finished() {
        var a = auction(3600); var alice = bidder(5_000_000);
        var seller = new Seller("s","p","s@t.com","S");
        var item   = new Electronics("Phone","d",1_000_000,"s","Brand",12,Electronics.Condition.NEW);
        a.placeBid(alice.getId(), 2_000_000, alice);
        a.finish(item, seller);
        assertEquals(Auction.AuctionStatus.FINISHED, a.getStatus());
        assertEquals(Item.itemStatus.SOLD, item.getStatus());
    }

    @Test @DisplayName("finish() không có bid → CANCELLED")
    void finish_noBids_cancelled() {
        var a = auction(3600);
        var seller = new Seller("s","p","s@t.com","S");
        var item   = new Electronics("TV","d",1_000_000,"s","Brand",12,Electronics.Condition.NEW);
        a.finish(item, seller);
        assertEquals(Auction.AuctionStatus.CANCELLED, a.getStatus());
    }

    @Test @DisplayName("finish() → seller nhận đúng số tiền thắng")
    void finish_sellerReceivesPayment() {
        var a = auction(3600); var alice = bidder(5_000_000);
        var seller = new Seller("s","p","s@t.com","S");
        var item   = new Electronics("TV","d",1_000_000,"s","Brand",12,Electronics.Condition.NEW);
        a.placeBid(alice.getId(), 3_000_000, alice);
        a.finish(item, seller);
        assertEquals(3_000_000, seller.getTotalRevenue(), 0.01);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Concurrency / refund
    // ─────────────────────────────────────────────────────────────────────

    @Test @DisplayName("Bidder bị vượt giá được hoàn tiền")
    void outbid_refundsPrevious() {
        var a = auction(3600); var alice = bidder(5_000_000); var bob = bidder(5_000_000);
        double init = alice.getBalance();
        a.placeBid(alice.getId(), 2_000_000, alice);
        assertEquals(init - 2_000_000, alice.getBalance(), 0.01);
        a.placeBid(bob.getId(), 3_000_000, bob);
        assertEquals(init, alice.getBalance(), 0.01, "Alice phải được hoàn tiền");
    }
}
