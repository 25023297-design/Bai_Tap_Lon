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
        // Làm sạch dữ liệu giữa các lần chạy test để tránh trùng lặp ID
        AuctionManager.getInstance().resetForTesting();
    }

    @Test
    @DisplayName("addItem() → danh sách items tăng lên")
    void addItem_increasesItemCount() {
        AuctionManager manager = AuctionManager.getInstance();
        int before = manager.getItems().size();

        // Sử dụng Seller thực tế để khớp với logic nghiệp vụ
        Electronics laptop = new Electronics(
                "item-123", "desc", 10000000, "seller-001",
                "Dell", 12, Electronics.Condition.NEW
        );
        manager.addItem(laptop);

        assertEquals(before + 1, manager.getItems().size());
    }
}
@DisplayName("AutoBidder - Kiểm tra đặt giá tự động")
class AutoBidderTest {

    private Bidder owner;
    private Bidder rival;

    @BeforeEach
    void setUp() {
        AuctionManager.getInstance().resetForTesting();
        // Khởi tạo người dùng sở hữu AutoBidder
        owner = new Bidder("auto-001", "pass", "auto@mail.com", "Auto User", 100000000);
        rival = new Bidder("rival-001", "pass", "rival@mail.com", "Rival User", 50000000);

        AuctionManager.getInstance().addUser(owner);
        AuctionManager.getInstance().addUser(rival);
    }

    private Auction createRunningAuction() {
        // Đăng ký Item vào Manager để Auction.java có thể gọi isValidBid()
        Electronics laptop = new Electronics("item-001", "desc", 25000000, "seller-001", "Dell", 12, Electronics.Condition.NEW);
        AuctionManager.getInstance().addItem(laptop);

        Auction auction = new Auction("item-001", "seller-001", LocalDateTime.now().minusMinutes(5), LocalDateTime.now().plusHours(2), 25000000);
        auction.setStatus(Auction.AuctionStatus.RUNNING);
        return auction;
    }

    @Test
    @DisplayName("AutoBidder tự đặt khi bị vượt qua")
    void autoBidder_bidsWhenOutbid() {
        Auction auction = createRunningAuction();

        // Thêm đối tượng owner vào tham số cuối cùng
        AutoBidder autoBidder = new AutoBidder(
                owner.getId(), owner.getFullName(),
                35000000, 1000000, auction, owner
        );
        auction.addObserver(autoBidder);

        //  Truyền đối tượng rival vào để thực hiện thanh toán
        auction.placeBid(rival.getId(), 26000000, rival);

        // 26tr + 1tr = 27tr. AutoBidder tự đặt thành công.
        assertEquals(27000000, auction.getCurrentHighestBid());
        assertEquals(owner.getId(), auction.getCurrentLeaderId());
    }

    @Test
    @DisplayName("AutoBidder KHÔNG phản ứng với bid của chính mình")
    void autoBidder_doesNotReactToOwnBid() {
        Auction auction = createRunningAuction();
        AutoBidder autoBidder = new AutoBidder(owner.getId(), owner.getFullName(), 35000000, 1000000, auction, owner);
        auction.addObserver(autoBidder);

        // Robot tự đặt giá lần đầu
        auction.placeBid(owner.getId(), 26000000, owner);

        // Giá phải giữ nguyên ở 26tr, không được tự "vượt" chính mình (tránh loop vô tận)
        assertEquals(26000000, auction.getCurrentHighestBid());
    }
}


@DisplayName("Observer - Kiểm tra thông báo realtime")
class ObserverTest {

    static class MockObserver implements BidObserver {
        int callCount = 0;

        @Override
        public void onNewBid(String auctionId, String bidderId, double newPrice) {
            callCount++;
        }
    }

    private Bidder tester;

    @BeforeEach
    void setUp() {
        AuctionManager.getInstance().resetForTesting();
        tester = new Bidder("bidder-001", "pass", "t@mail.com", "Tester", 50000000);
    }

    private Auction createRunningAuction() {
        Electronics item = new Electronics("item-001", "desc", 25000000, "seller-001", "Dell", 12, Electronics.Condition.NEW);
        AuctionManager.getInstance().addItem(item);

        Auction auction = new Auction("item-001", "seller-001", LocalDateTime.now().minusMinutes(5), LocalDateTime.now().plusHours(2), 25000000);
        auction.setStatus(Auction.AuctionStatus.RUNNING);
        return auction;
    }

    @Test
    @DisplayName("Observer nhận thông báo khi có bid mới")
    void observer_receivesNotificationOnNewBid() {
        Auction auction = createRunningAuction();
        MockObserver observer = new MockObserver();
        auction.addObserver(observer);


        auction.placeBid(tester.getId(), 26000000, tester);

        assertEquals(1, observer.callCount);
    }
}
