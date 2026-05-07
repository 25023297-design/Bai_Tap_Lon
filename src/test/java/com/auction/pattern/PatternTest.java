package com.auction.pattern;

import com.auction.model.Auction;
import com.auction.model.item.Electronics;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


@DisplayName("AuctionManager - Kiểm tra Singleton Pattern")
class AuctionManagerTest {

    @BeforeEach
    void resetSingleton() {
        // Reset Singleton trước mỗi test để tránh state bị ô nhiễm giữa các test
        AuctionManager.resetForTesting();
    }

    @Test
    @DisplayName("getInstance() nhiều lần → cùng 1 object")
    void getInstance_multipleCalls_returnsSameObject() {
        AuctionManager m1 = AuctionManager.getInstance();
        AuctionManager m2 = AuctionManager.getInstance();
        AuctionManager m3 = AuctionManager.getInstance();

        // Phải là cùng 1 object (==, không phải equals)
        assertSame(m1, m2);
        assertSame(m2, m3);
    }

    @Test
    @DisplayName("addUser() → danh sách users tăng lên")
    void addUser_increasesUserCount() {
        AuctionManager manager = AuctionManager.getInstance();
        int before = manager.getUsers().size();

        Bidder bidder = new Bidder("test_user_" + System.currentTimeMillis(),
                "pass", "test@email.com", "Test User", 10000000);
        manager.addUser(bidder);

        assertEquals(before + 1, manager.getUsers().size());
    }

    @Test
    @DisplayName("addItem() → danh sách items tăng lên")
    void addItem_increasesItemCount() {
        AuctionManager manager = AuctionManager.getInstance();
        int before = manager.getItems().size();

        Electronics laptop = new Electronics(
                "Test Laptop", "desc", 10000000, "seller-001",
                "Dell", 12, Electronics.Condition.NEW
        );
        manager.addItem(laptop);

        assertEquals(before + 1, manager.getItems().size());
    }

    @Test
    @DisplayName("addAuction() → danh sách auctions tăng lên")
    void addAuction_increasesAuctionCount() {
        AuctionManager manager = AuctionManager.getInstance();
        int before = manager.getAuctions().size();

        Auction auction = new Auction(
                "item-test", "seller-test",
                LocalDateTime.now().minusMinutes(1),
                LocalDateTime.now().plusHours(1),
                10000000
        );
        manager.addAuction(auction);

        assertEquals(before + 1, manager.getAuctions().size());
    }
}

@DisplayName("AutoBidder - Kiểm tra đặt giá tự động")
class AutoBidderTest {

    private Auction createRunningAuction() {
        Auction auction = new Auction(
                "item-001", "seller-001",
                LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusHours(2),
                25000000
        );
        auction.setStatus(Auction.AuctionStatus.RUNNING);
        return auction;
    }

    @Test
    @DisplayName("AutoBidder tự đặt khi bị vượt qua")
    void autoBidder_bidsWhenOutbid() {
        Auction auction = createRunningAuction();
        String autoBidderId = "auto-001";
        String rivalId      = "rival-001";

        AutoBidder autoBidder = new AutoBidder(
                autoBidderId, "Auto Bidder",
                35000000,
                1000000,
                auction
        );
        auction.addObserver(autoBidder);

        // Rival đặt giá → AutoBidder tự phản ứng
        auction.placeBid(rivalId, 26000000);
        // 26000000 + 1000000 = 27000000
        assertEquals(27000000, auction.getCurrentHighestBid());
        assertEquals(autoBidderId, auction.getCurrentLeaderId());
    }

    @Test
    @DisplayName("AutoBidder KHÔNG phản ứng với bid của chính mình")
    void autoBidder_doesNotReactToOwnBid() {
        Auction auction = createRunningAuction();
        String autoBidderId = "auto-001";

        AutoBidder autoBidder = new AutoBidder(
                autoBidderId, "Auto Bidder",
                35000000, 1000000, auction
        );
        auction.addObserver(autoBidder);


        auction.placeBid(autoBidderId, 26000000);

        // Giá không được tăng lên thêm (không có loop)
        assertEquals(26000000, auction.getCurrentHighestBid());
    }

    @Test
    @DisplayName("AutoBidder dừng khi bid vượt maxBid")
    void autoBidder_stopsWhenExceedsMaxBid() {
        Auction auction = createRunningAuction();
        String autoBidderId = "auto-001";
        String rivalId      = "rival-001";

        AutoBidder autoBidder = new AutoBidder(
                autoBidderId, "Auto Bidder",
                30000000,   // maxBid: 30 triệu
                1000000,    // increment
                auction
        );
        auction.addObserver(autoBidder);

        // Rival đặt 30 triệu → AutoBidder muốn đặt 31 triệu nhưng vượt maxBid
        auction.placeBid(rivalId, 30000000);

        // Rival vẫn là người dẫn đầu vì AutoBidder dừng
        assertEquals(rivalId, auction.getCurrentLeaderId());
        assertEquals(30000000, auction.getCurrentHighestBid());
    }

    @Test
    @DisplayName("getMaxBid() và getIncrement() trả về đúng giá trị")
    void autoBidder_gettersReturnCorrectValues() {
        Auction auction = createRunningAuction();
        AutoBidder autoBidder = new AutoBidder(
                "auto-001", "Auto",
                35000000, 1000000, auction
        );

        assertEquals(35000000, autoBidder.getMaxBid());
        assertEquals(1000000, autoBidder.getIncrement());
    }
}


@DisplayName("Observer - Kiểm tra thông báo realtime")
class ObserverTest {

    // Observer giả để đếm số lần nhận thông báo
    static class MockObserver implements BidObserver {
        int callCount = 0;
        String lastAuctionId;
        String lastBidderId;
        double lastPrice;

        @Override
        public void onNewBid(String auctionId, String bidderId, double newPrice) {
            callCount++;
            lastAuctionId = auctionId;
            lastBidderId  = bidderId;
            lastPrice     = newPrice;
        }
    }

    private Auction createRunningAuction() {
        Auction auction = new Auction(
                "item-001", "seller-001",
                LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusHours(2),
                25000000
        );
        auction.setStatus(Auction.AuctionStatus.RUNNING);
        return auction;
    }

    @Test
    @DisplayName("Observer nhận thông báo khi có bid mới")
    void observer_receivesNotificationOnNewBid() {
        Auction auction = createRunningAuction();
        MockObserver observer = new MockObserver();
        auction.addObserver(observer);

        auction.placeBid("bidder-001", 26000000);

        assertEquals(1, observer.callCount);
    }

    @Test
    @DisplayName("Observer nhận đúng thông tin bid")
    void observer_receivesCorrectBidInfo() {
        Auction auction = createRunningAuction();
        MockObserver observer = new MockObserver();
        auction.addObserver(observer);

        auction.placeBid("bidder-001", 26000000);

        assertEquals("bidder-001", observer.lastBidderId);
        assertEquals(26000000, observer.lastPrice);
    }

    @Test
    @DisplayName("Nhiều observer → tất cả đều nhận thông báo")
    void multipleObservers_allReceiveNotification() {
        Auction auction = createRunningAuction();
        MockObserver obs1 = new MockObserver();
        MockObserver obs2 = new MockObserver();
        MockObserver obs3 = new MockObserver();
        auction.addObserver(obs1);
        auction.addObserver(obs2);
        auction.addObserver(obs3);

        auction.placeBid("bidder-001", 26000000);

        assertEquals(1, obs1.callCount);
        assertEquals(1, obs2.callCount);
        assertEquals(1, obs3.callCount);
    }

    @Test
    @DisplayName("3 lần đặt giá → observer nhận 3 thông báo")
    void observer_receivesNotificationForEachBid() {
        Auction auction = createRunningAuction();
        MockObserver observer = new MockObserver();
        auction.addObserver(observer);

        auction.placeBid("bidder-001", 26000000);
        auction.placeBid("bidder-002", 28000000);
        auction.placeBid("bidder-001", 30000000);

        assertEquals(3, observer.callCount);
    }

    @Test
    @DisplayName("removeObserver() → không nhận thông báo nữa")
    void removeObserver_stopsReceivingNotifications() {
        Auction auction = createRunningAuction();
        MockObserver observer = new MockObserver();
        auction.addObserver(observer);

        auction.placeBid("bidder-001", 26000000);
        assertEquals(1, observer.callCount);

        auction.removeObserver(observer);
        auction.placeBid("bidder-002", 28000000);

        // Vẫn là 1, không tăng thêm
        assertEquals(1, observer.callCount);
    }

    @Test
    @DisplayName("Bid không hợp lệ → observer KHÔNG nhận thông báo")
    void invalidBid_observerDoesNotReceiveNotification() {
        Auction auction = createRunningAuction();
        MockObserver observer = new MockObserver();
        auction.addObserver(observer);

        // Đặt giá thấp hơn → không hợp lệ → không thông báo
        auction.placeBid("bidder-001", 10000000);

        assertEquals(0, observer.callCount);
    }
}
