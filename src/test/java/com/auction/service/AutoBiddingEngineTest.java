package com.auction.service;

import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.pattern.AutoBidder;
import com.auction.pattern.BidObserver;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests cho AutoBiddingEngine (không cần DB).
 */
class AutoBiddingEngineTest {

    // ── Standalone auction stub (không cần DB) ───────────────────────────
    static class StandaloneAuction extends Auction {
        private String leaderId;
        private Bidder leader;
        private double highBid;
        private final List<BidObserver> obs = new ArrayList<>();

        StandaloneAuction(double startPrice) {
            super("item", "seller",
                    LocalDateTime.now().minusMinutes(1),
                    LocalDateTime.now().plusHours(2),
                    startPrice);
            this.highBid = startPrice;
            setStatus(AuctionStatus.RUNNING);
        }

        @Override
        public synchronized boolean placeBid(String bidderId, double amount,
                                              com.auction.model.user.User user) {
            if (getStatus() != AuctionStatus.RUNNING) return false;
            if (amount <= highBid) return false;
            if (!(user instanceof Bidder)) return false;
            if (!user.isActive()) return false;
            Bidder nb = (Bidder) user;
            if (!nb.pay(amount)) return false;
            if (leader != null) leader.refund(highBid);
            getBidHistory().forEach(b -> {
                if (b.getStatus() == BidTransaction.BidStatus.ACTIVE)
                    b.setStatus(BidTransaction.BidStatus.OUTBID);
            });
            getBidHistory().add(new BidTransaction(bidderId, getId(), amount));
            leaderId = bidderId; leader = nb; highBid = amount;
            new ArrayList<>(obs).forEach(o -> o.onNewBid(getId(), bidderId, amount));
            return true;
        }

        @Override public void finish(Item i, Seller s) { setStatus(AuctionStatus.FINISHED); }
        @Override public double getCurrentHighestBid() { return highBid; }
        @Override public String getCurrentLeaderId()   { return leaderId; }
        @Override public void addObserver(BidObserver o)    { obs.add(o); }
        @Override public void removeObserver(BidObserver o) { obs.remove(o); }
    }

    private Bidder bidder(String tag, double balance) {
        return new Bidder(tag, "pass", tag + "@t.com", "User " + tag, balance);
    }

    // ── autoBid() ────────────────────────────────────────────────────────

    @Test
    @DisplayName("autoBid() đặt giá thành công khi còn trong giới hạn max")
    void autoBid_withinMax_returnsTrue() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder alice = bidder("alice", 10_000_000);

        boolean result = AutoBiddingEngine.autoBid(auction, alice.getId(),
                5_000_000, 500_000, alice);

        assertTrue(result, "autoBid phải thành công khi nextBid ≤ maxPrice");
        assertEquals(1_500_000, auction.getCurrentHighestBid(), 0.01);
    }

    @Test
    @DisplayName("autoBid() dừng khi nextBid vượt maxPrice")
    void autoBid_exceedsMax_returnsFalse() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder alice = bidder("alice", 10_000_000);

        // max = 1.2tr, increment = 500k → nextBid = 1.5tr > max → từ chối
        boolean result = AutoBiddingEngine.autoBid(auction, alice.getId(),
                1_200_000, 500_000, alice);

        assertFalse(result, "autoBid phải từ chối khi nextBid > maxPrice");
        assertEquals(1_000_000, auction.getCurrentHighestBid(), 0.01,
                "Giá không được thay đổi khi autoBid thất bại");
    }

    @Test
    @DisplayName("autoBid() thất bại khi số dư không đủ")
    void autoBid_insufficientBalance_returnsFalse() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder poor = bidder("poor", 100); // gần như không có tiền

        boolean result = AutoBiddingEngine.autoBid(auction, poor.getId(),
                5_000_000, 500_000, poor);

        assertFalse(result, "autoBid phải thất bại khi số dư không đủ");
    }

    @Test
    @DisplayName("autoBid() không hoạt động khi phiên đã FINISHED")
    void autoBid_finishedAuction_returnsFalse() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        auction.setStatus(Auction.AuctionStatus.FINISHED);
        Bidder alice = bidder("alice", 10_000_000);

        boolean result = AutoBiddingEngine.autoBid(auction, alice.getId(),
                5_000_000, 500_000, alice);

        assertFalse(result, "autoBid phải thất bại khi phiên đã kết thúc");
    }

    // ── registerAutoBidder() ─────────────────────────────────────────────

    @Test
    @DisplayName("registerAutoBidder() trả về AutoBidder đã được đăng ký")
    void registerAutoBidder_returnsRegisteredObserver() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder alice = bidder("alice", 10_000_000);
        Bidder bob   = bidder("bob",   10_000_000);

        AutoBidder ab = AutoBiddingEngine.registerAutoBidder(auction, alice, 5_000_000, 200_000);
        assertNotNull(ab, "registerAutoBidder phải trả về AutoBidder khác null");

        // Bob vượt → AutoBidder của Alice phản ứng tự động
        auction.placeBid(alice.getId(), 1_200_000, alice);
        auction.placeBid(bob.getId(),   1_500_000, bob);

        assertEquals(1_700_000, auction.getCurrentHighestBid(), 0.01,
                "AutoBidder đã đăng ký phải tự đặt 1.5tr + 200k = 1.7tr");
    }

    @Test
    @DisplayName("registerAutoBidder() có thể hủy đăng ký bằng removeObserver")
    void registerAutoBidder_canBeRemoved() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder alice = bidder("alice", 10_000_000);
        Bidder bob   = bidder("bob",   10_000_000);

        AutoBidder ab = AutoBiddingEngine.registerAutoBidder(auction, alice, 5_000_000, 200_000);
        auction.placeBid(alice.getId(), 1_200_000, alice);

        // Hủy đăng ký
        auction.removeObserver(ab);

        // Bob vượt → Alice KHÔNG tự động phản ứng nữa
        auction.placeBid(bob.getId(), 1_500_000, bob);

        assertEquals(1_500_000, auction.getCurrentHighestBid(), 0.01,
                "Sau khi removeObserver, AutoBidder không được phản ứng");
        assertEquals(bob.getId(), auction.getCurrentLeaderId());
    }
}
