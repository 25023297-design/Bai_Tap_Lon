package com.auction.pattern;

import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests cho AutoBidder (Observer pattern).
 * Dùng StandaloneAuction (không cần DB) – tái sử dụng pattern từ AuctionTest.
 */
class AutoBidderTest {

    // Re-use standalone auction stub (không import, tái khai báo gọn)
    static class StandaloneAuction extends Auction {
        private String leaderId; private Bidder leader; private double highBid;
        StandaloneAuction(double start) {
            super("item","seller",
                    LocalDateTime.now().minusSeconds(1),
                    LocalDateTime.now().plusHours(2), start);
            this.highBid = start;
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
            // Notify observers (phải gọi qua reflect hoặc interface trực tiếp)
            _fireObservers(bidderId, amount);
            return true;
        }
        @Override public void finish(Item i, Seller s) { setStatus(AuctionStatus.FINISHED); }
        @Override public double getCurrentHighestBid() { return highBid; }
        @Override public String getCurrentLeaderId()   { return leaderId; }

        // Gọi observers trực tiếp (không cần reflection - override public addObserver)
        private java.util.List<BidObserver> _obs = new java.util.ArrayList<>();
        @Override public void addObserver(BidObserver o)    { _obs.add(o); }
        @Override public void removeObserver(BidObserver o) { _obs.remove(o); }
        void _fireObservers(String bid, double price) {
            new java.util.ArrayList<>(_obs).forEach(o -> o.onNewBid(getId(), bid, price));
        }
    }

    private Bidder bidder(String tag, double bal) {
        return new Bidder(tag,"pass",tag+"@t.com","User "+tag, bal);
    }

    @Test @DisplayName("AutoBidder tự đặt giá khi bị người khác vượt")
    void autoBidder_reactsWhenOutbid() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder alice = bidder("alice", 10_000_000);
        Bidder bob   = bidder("bob",   10_000_000);

        AutoBidder ab = new AutoBidder(alice.getId(), "Alice",
                5_000_000, 200_000, auction, alice);
        auction.addObserver(ab);

        auction.placeBid(alice.getId(), 1_200_000, alice);
        auction.placeBid(bob.getId(),   1_500_000, bob); // bob vượt → auto Alice phản ứng

        // Auto Alice đặt 1.5tr + 200k = 1.7tr
        assertEquals(1_700_000, auction.getCurrentHighestBid(), 0.01,
                "AutoBidder phải đặt 1.7tr sau khi Bob vượt");
    }

    @Test @DisplayName("AutoBidder dừng khi vượt maxBid")
    void autoBidder_stopsAtMaxBid() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder alice = bidder("alice", 50_000_000);
        Bidder bob   = bidder("bob",   50_000_000);

        // Alice max = 1.6tr, bước 100k
        AutoBidder ab = new AutoBidder(alice.getId(), "Alice", 1_600_000, 100_000, auction, alice);
        auction.addObserver(ab);

        auction.placeBid(alice.getId(), 1_100_000, alice);
        // Bob đặt 1.6tr → auto Alice muốn 1.7tr nhưng vượt max → không đặt
        auction.placeBid(bob.getId(), 1_600_000, bob);

        assertEquals(1_600_000, auction.getCurrentHighestBid(), 0.01,
                "Giá không được tăng vì AutoBidder đã vượt max");
        assertEquals(bob.getId(), auction.getCurrentLeaderId(),
                "Bob vẫn là người dẫn đầu");
    }

    @Test @DisplayName("AutoBidder không phản ứng với bid của chính mình (no infinite loop)")
    void autoBidder_ignoresOwnBid() {
        StandaloneAuction auction = new StandaloneAuction(1_000_000);
        Bidder alice = bidder("alice", 50_000_000);

        AutoBidder ab = new AutoBidder(alice.getId(), "Alice", 10_000_000, 100_000, auction, alice);
        auction.addObserver(ab);

        // Alice đặt thủ công → observer của chính Alice không được phản ứng
        auction.placeBid(alice.getId(), 1_500_000, alice);

        assertEquals(1_500_000, auction.getCurrentHighestBid(), 0.01,
                "Không được loop tự đặt giá theo bid của chính mình");
    }
}
