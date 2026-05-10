package com.auction.model;

import com.auction.model.Auction.AuctionStatus;
import com.auction.model.item.Electronics;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.pattern.AuctionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Auction - Kiểm tra logic phiên đấu giá")
public class AuctionTest {

    private Bidder bidder1;
    private Bidder bidder2;
    private Seller sellerObj;
    private Item laptop;
    private Auction auction;

    @BeforeEach
    void setUp() {
        // Khởi tạo đối tượng để có cái mà truyền vào hàm
        bidder1 = new Bidder("bidder-001", "123", "b1@mail.com", "User 1", 50000000);
        bidder2 = new Bidder("bidder-002", "123", "b2@mail.com", "User 2", 50000000);
        sellerObj = new Seller("seller-001", "123", "s@mail.com", "Seller");
        laptop = new Electronics("item-001", "Laptop", 25000000, "seller-001", "Dell", 12, Electronics.Condition.NEW);

        // Đăng ký vào Manager (Bắt buộc để fix lỗi Dead Code ở Ảnh 2, 3)
        AuctionManager.getInstance().addItem(laptop);

        auction = new Auction(
                "item-001", "seller-001",
                LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusHours(2),
                25000000
        );
        auction.setStatus(AuctionStatus.RUNNING);
    }

    // ── TRẠNG THÁI BAN ĐẦU ───────────────────────────────────────────
    @Test
    @DisplayName("Phiên mới tạo: giá ban đầu đúng")
    void newAuction_hasCorrectStartingPrice() {
        assertEquals(25000000, auction.getCurrentHighestBid());
    }

    @Test
    @DisplayName("Phiên mới tạo: chưa có người dẫn đầu")
    void newAuction_hasNoLeader() {
        assertNull(auction.getCurrentLeaderId());
    }

    @Test
    @DisplayName("Phiên mới tạo: lịch sử đặt giá rỗng")
    void newAuction_bidHistoryIsEmpty() {
        assertTrue(auction.getBidHistory().isEmpty());
    }

    // ── PLACE BID HỢP LỆ ─────────────────────────────────────────────
    @Test
    @DisplayName("Đặt giá hợp lệ → trả về true")
    void placeBid_validAmount_returnsTrue() {
        assertTrue(auction.placeBid(bidder1.getId(), 26000000, bidder1));
    }

    @Test
    @DisplayName("Đặt giá hợp lệ → cập nhật giá cao nhất")
    void placeBid_validAmount_updatesHighestBid() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        assertEquals(26000000, auction.getCurrentHighestBid());
    }

    @Test
    @DisplayName("Đặt giá hợp lệ → cập nhật người dẫn đầu")
    void placeBid_validAmount_updatesLeader() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        assertEquals(bidder1.getId(), auction.getCurrentLeaderId());
    }

    @Test
    @DisplayName("Đặt giá hợp lệ → thêm vào lịch sử")
    void placeBid_validAmount_addsToBidHistory() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        assertEquals(1, auction.getBidHistory().size());
    }

    // ── PLACE BID KHÔNG HỢP LỆ ───────────────────────────────────────
    @Test
    @DisplayName("Đặt giá thấp hơn giá hiện tại → false")
    void placeBid_lowerThanCurrent_returnsFalse() {
        assertFalse(auction.placeBid(bidder1.getId(), 20000000, bidder1));
    }

    @Test
    @DisplayName("Đặt giá bằng giá hiện tại → false")
    void placeBid_equalToCurrent_returnsFalse() {
        assertFalse(auction.placeBid(bidder1.getId(), 25000000, bidder1));
    }

    @Test
    @DisplayName("Đặt giá thấp khi phiên OPEN → false")
    void placeBid_whenStatusOpen_returnsFalse() {
        auction.setStatus(AuctionStatus.OPEN);
        assertFalse(auction.placeBid(bidder1.getId(), 26000000, bidder1));
    }

    @Test
    @DisplayName("Đặt giá khi phiên FINISHED → false")
    void placeBid_whenStatusFinished_returnsFalse() {
        auction.setStatus(AuctionStatus.FINISHED);
        assertFalse(auction.placeBid(bidder1.getId(), 26000000, bidder1));
    }

    @Test
    @DisplayName("Đặt giá khi phiên CANCELLED → false")
    void placeBid_whenStatusCancelled_returnsFalse() {
        auction.setStatus(AuctionStatus.CANCELLED);
        assertFalse(auction.placeBid(bidder1.getId(), 26000000, bidder1));
    }

    // ── OUTBID ───────────────────────────────────────────────────────
    @Test
    @DisplayName("Bidder 2 vượt Bidder 1 → Bidder 1 bị OUTBID")
    void placeBid_secondBid_firstBidBecomesOutbid() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        auction.placeBid(bidder2.getId(), 28000000, bidder2);

        BidTransaction firstBid = auction.getBidHistory().get(0);
        assertEquals(BidTransaction.BidStatus.OUTBID, firstBid.getStatus());
    }

    @Test
    @DisplayName("Bidder 2 vượt → Bidder 2 là người dẫn đầu")
    void placeBid_secondBid_updatesLeaderCorrectly() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        auction.placeBid(bidder2.getId(), 28000000, bidder2);
        assertEquals(bidder2.getId(), auction.getCurrentLeaderId());
    }

    @Test
    @DisplayName("3 lần đặt giá → lịch sử có 3 bản ghi")
    void placeBid_threeTimes_historyHasThreeEntries() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        auction.placeBid(bidder2.getId(), 28000000, bidder2);
        auction.placeBid(bidder1.getId(), 30000000, bidder1);
        assertEquals(3, auction.getBidHistory().size());
    }

    // ── FINISH: có người thắng ────────────────────────────────────────
    @Test
    @DisplayName("finish() có người đặt giá → trạng thái FINISHED")
    void finish_withBids_statusBecomesFinished() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        auction.finish(null,null);
        assertEquals(AuctionStatus.FINISHED, auction.getStatus());
    }

    @Test
    @DisplayName("finish() có người đặt giá → bid cuối là WON")
    void finish_withBids_lastBidBecomesWon() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        auction.placeBid(bidder2.getId(), 28000000, bidder2);
        auction.finish(null,null);

        // Bid cuối cùng phải là WON
        List<BidTransaction> history = auction.getBidHistory();
        BidTransaction lastBid = history.get(history.size() - 1);
        assertEquals(BidTransaction.BidStatus.WON, lastBid.getStatus());
    }

    @Test
    @DisplayName("finish() có người đặt giá → người thắng đúng")
    void finish_withBids_winnerIsLastLeader() {
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        auction.placeBid(bidder2.getId(), 28000000, bidder2);
        auction.finish(null,null);
        assertEquals(bidder2.getId(), auction.getCurrentLeaderId());
    }

    // ── FINISH: không ai đặt giá ─────────────────────────────────────
    @Test
    @DisplayName("finish() không có bid → trạng thái CANCELLED")
    void finish_noBids_statusBecomesCancelled() {
        auction.finish(null,null);
        assertEquals(AuctionStatus.CANCELLED, auction.getStatus());
    }

    // ── FINISH: phiên chưa RUNNING ────────────────────────────────────
    @Test
    @DisplayName("finish() khi phiên OPEN → không đổi trạng thái")
    void finish_whenStatusOpen_doesNothing() {
        auction.setStatus(AuctionStatus.OPEN);
        auction.finish(null,null);
        // Vẫn là OPEN, không thay đổi
        assertEquals(AuctionStatus.OPEN, auction.getStatus());
    }

    // ── ANTI-SNIPING ──────────────────────────────────────────────────
    @Test
    @DisplayName("Anti-sniping: bid trong 30 giây cuối → gia hạn thêm 60 giây")
    void placeBid_inLast30Seconds_extendsEndTime() {
        // Tạo phiên sắp hết giờ (còn 20 giây)
        Auction snipingAuction = new Auction(
                "item-002", sellerObj.getUsername(),
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusSeconds(20), // còn 20 giây
                25000000
        );
        snipingAuction.setStatus(AuctionStatus.RUNNING);

        LocalDateTime endTimeBefore = snipingAuction.getEndTime();
        snipingAuction.placeBid(bidder1.getId(), 26000000, bidder1);
        LocalDateTime endTimeAfter = snipingAuction.getEndTime();

        // endTime phải tăng thêm ít nhất 60 giây
        assertTrue(endTimeAfter.isAfter(endTimeBefore.plusSeconds(59)));
    }

    @Test
    @DisplayName("Không anti-sniping: bid khi còn nhiều thời gian → endTime không đổi")
    void placeBid_withTimeRemaining_doesNotExtendEndTime() {
        // Phiên còn 2 tiếng → không trigger anti-sniping
        LocalDateTime endTimeBefore = auction.getEndTime();
        auction.placeBid(bidder1.getId(), 26000000, bidder1);
        LocalDateTime endTimeAfter = auction.getEndTime();

        assertEquals(endTimeBefore, endTimeAfter);
    }
}
