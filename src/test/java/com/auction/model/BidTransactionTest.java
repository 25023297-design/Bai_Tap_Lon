package com.auction.model;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class BidTransactionTest {

    @Test
    @DisplayName("BidTransaction khởi tạo với trạng thái ACTIVE")
    void constructor_defaultStatusIsActive() {
        BidTransaction bid = new BidTransaction("bidder-1", "auction-1", 1_500_000);
        assertEquals(BidTransaction.BidStatus.ACTIVE, bid.getStatus());
    }

    @Test
    @DisplayName("BidTransaction lưu đúng các giá trị")
    void constructor_storesValuesCorrectly() {
        BidTransaction bid = new BidTransaction("bidder-A", "auction-B", 2_500_000);
        assertEquals("bidder-A",   bid.getBidderId());
        assertEquals("auction-B",  bid.getAuctionId());
        assertEquals(2_500_000,    bid.getAmount(), 0.01);
        assertNotNull(bid.getBidTime(), "bidTime không được null");
    }

    @Test
    @DisplayName("setStatus thay đổi trạng thái đúng")
    void setStatus_changesStatus() {
        BidTransaction bid = new BidTransaction("b1", "a1", 1_000_000);
        bid.setStatus(BidTransaction.BidStatus.OUTBID);
        assertEquals(BidTransaction.BidStatus.OUTBID, bid.getStatus());
    }

    @Test
    @DisplayName("toString trả về chuỗi không null")
    void toString_notNull() {
        BidTransaction bid = new BidTransaction("b1", "a1", 1_000_000);
        assertNotNull(bid.toString());
        assertTrue(bid.toString().contains("b1"));
    }
}
