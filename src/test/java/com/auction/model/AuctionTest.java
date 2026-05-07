package com.auction.model;

import com.auction.model.Auction.AuctionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Auction - Kiểm tra logic phiên đấu giá")
public class AuctionTest {

    private Auction auction;
    private final String BIDDER_1 = "bidder-001";
    private final String BIDDER_2 = "bidder-002";
    private final String SELLER   = "seller-001";

    @BeforeEach
    void setUp() {
        // Tạo phiên mới trước mỗi test
        auction = new Auction(
                "item-001", SELLER,
                LocalDateTime.now().minusMinutes(5),  // đã bắt đầu
                LocalDateTime.now().plusHours(2),      // còn 2 tiếng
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
        assertTrue(auction.placeBid(BIDDER_1, 26000000));
    }

    @Test
    @DisplayName("Đặt giá hợp lệ → cập nhật giá cao nhất")
    void placeBid_validAmount_updatesHighestBid() {
        auction.placeBid(BIDDER_1, 26000000);
        assertEquals(26000000, auction.getCurrentHighestBid());
    }

    @Test
    @DisplayName("Đặt giá hợp lệ → cập nhật người dẫn đầu")
    void placeBid_validAmount_updatesLeader() {
        auction.placeBid(BIDDER_1, 26000000);
        assertEquals(BIDDER_1, auction.getCurrentLeaderId());
    }

    @Test
    @DisplayName("Đặt giá hợp lệ → thêm vào lịch sử")
    void placeBid_validAmount_addsToBidHistory() {
        auction.placeBid(BIDDER_1, 26000000);
        assertEquals(1, auction.getBidHistory().size());
    }

    // ── PLACE BID KHÔNG HỢP LỆ ───────────────────────────────────────
    @Test
    @DisplayName("Đặt giá thấp hơn giá hiện tại → false")
    void placeBid_lowerThanCurrent_returnsFalse() {
        assertFalse(auction.placeBid(BIDDER_1, 20000000));
    }

    @Test
    @DisplayName("Đặt giá bằng giá hiện tại → false")
    void placeBid_equalToCurrent_returnsFalse() {
        assertFalse(auction.placeBid(BIDDER_1, 25000000));
    }

    @Test
    @DisplayName("Đặt giá thấp khi phiên OPEN → false")
    void placeBid_whenStatusOpen_returnsFalse() {
        auction.setStatus(AuctionStatus.OPEN);
        assertFalse(auction.placeBid(BIDDER_1, 26000000));
    }

    @Test
    @DisplayName("Đặt giá khi phiên FINISHED → false")
    void placeBid_whenStatusFinished_returnsFalse() {
        auction.setStatus(AuctionStatus.FINISHED);
        assertFalse(auction.placeBid(BIDDER_1, 26000000));
    }

    @Test
    @DisplayName("Đặt giá khi phiên CANCELLED → false")
    void placeBid_whenStatusCancelled_returnsFalse() {
        auction.setStatus(AuctionStatus.CANCELLED);
        assertFalse(auction.placeBid(BIDDER_1, 26000000));
    }

    // ── OUTBID ───────────────────────────────────────────────────────
    @Test
    @DisplayName("Bidder 2 vượt Bidder 1 → Bidder 1 bị OUTBID")
    void placeBid_secondBid_firstBidBecomesOutbid() {
        auction.placeBid(BIDDER_1, 26000000);
        auction.placeBid(BIDDER_2, 28000000);

        BidTransaction firstBid = auction.getBidHistory().get(0);
        assertEquals(BidTransaction.BidStatus.OUTBID, firstBid.getStatus());
    }

    @Test
    @DisplayName("Bidder 2 vượt → Bidder 2 là người dẫn đầu")
    void placeBid_secondBid_updatesLeaderCorrectly() {
        auction.placeBid(BIDDER_1, 26000000);
        auction.placeBid(BIDDER_2, 28000000);
        assertEquals(BIDDER_2, auction.getCurrentLeaderId());
    }

    @Test
    @DisplayName("3 lần đặt giá → lịch sử có 3 bản ghi")
    void placeBid_threeTimes_historyHasThreeEntries() {
        auction.placeBid(BIDDER_1, 26000000);
        auction.placeBid(BIDDER_2, 28000000);
        auction.placeBid(BIDDER_1, 30000000);
        assertEquals(3, auction.getBidHistory().size());
    }

    // ── FINISH: có người thắng ────────────────────────────────────────
    @Test
    @DisplayName("finish() có người đặt giá → trạng thái FINISHED")
    void finish_withBids_statusBecomesFinished() {
        auction.placeBid(BIDDER_1, 26000000);
        auction.finish();
        assertEquals(AuctionStatus.FINISHED, auction.getStatus());
    }

    @Test
    @DisplayName("finish() có người đặt giá → bid cuối là WON")
    void finish_withBids_lastBidBecomesWon() {
        auction.placeBid(BIDDER_1, 26000000);
        auction.placeBid(BIDDER_2, 28000000);
        auction.finish();

        // Bid cuối cùng phải là WON
        List<BidTransaction> history = auction.getBidHistory();
        BidTransaction lastBid = history.get(history.size() - 1);
        assertEquals(BidTransaction.BidStatus.WON, lastBid.getStatus());
    }

    @Test
    @DisplayName("finish() có người đặt giá → người thắng đúng")
    void finish_withBids_winnerIsLastLeader() {
        auction.placeBid(BIDDER_1, 26000000);
        auction.placeBid(BIDDER_2, 28000000);
        auction.finish();
        assertEquals(BIDDER_2, auction.getCurrentLeaderId());
    }

    // ── FINISH: không ai đặt giá ─────────────────────────────────────
    @Test
    @DisplayName("finish() không có bid → trạng thái CANCELLED")
    void finish_noBids_statusBecomesCancelled() {
        auction.finish();
        assertEquals(AuctionStatus.CANCELLED, auction.getStatus());
    }

    // ── FINISH: phiên chưa RUNNING ────────────────────────────────────
    @Test
    @DisplayName("finish() khi phiên OPEN → không đổi trạng thái")
    void finish_whenStatusOpen_doesNothing() {
        auction.setStatus(AuctionStatus.OPEN);
        auction.finish();
        // Vẫn là OPEN, không thay đổi
        assertEquals(AuctionStatus.OPEN, auction.getStatus());
    }

    // ── ANTI-SNIPING ──────────────────────────────────────────────────
    @Test
    @DisplayName("Anti-sniping: bid trong 30 giây cuối → gia hạn thêm 60 giây")
    void placeBid_inLast30Seconds_extendsEndTime() {
        // Tạo phiên sắp hết giờ (còn 20 giây)
        Auction snipingAuction = new Auction(
                "item-002", SELLER,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusSeconds(20), // còn 20 giây
                25000000
        );
        snipingAuction.setStatus(AuctionStatus.RUNNING);

        LocalDateTime endTimeBefore = snipingAuction.getEndTime();
        snipingAuction.placeBid(BIDDER_1, 26000000);
        LocalDateTime endTimeAfter = snipingAuction.getEndTime();

        // endTime phải tăng thêm ít nhất 60 giây
        assertTrue(endTimeAfter.isAfter(endTimeBefore.plusSeconds(59)));
    }

    @Test
    @DisplayName("Không anti-sniping: bid khi còn nhiều thời gian → endTime không đổi")
    void placeBid_withTimeRemaining_doesNotExtendEndTime() {
        // Phiên còn 2 tiếng → không trigger anti-sniping
        LocalDateTime endTimeBefore = auction.getEndTime();
        auction.placeBid(BIDDER_1, 26000000);
        LocalDateTime endTimeAfter = auction.getEndTime();

        assertEquals(endTimeBefore, endTimeAfter);
    }
}
