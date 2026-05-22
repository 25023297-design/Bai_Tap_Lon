package com.auction.model;

import com.auction.model.user.Bidder;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class BidderTest {

    @Test
    @DisplayName("pay() trả về false khi số dư không đủ")
    void pay_insufficientBalance_returnsFalse() {
        Bidder bidder = new Bidder("alice", "pass", "alice@test.com", "Alice", 500_000);
        assertFalse(bidder.pay(1_000_000));
        assertEquals(500_000, bidder.getBalance(), 0.01, "Số dư không đổi khi pay thất bại");
    }

    @Test
    @DisplayName("pay() trừ đúng số dư khi đủ tiền")
    void pay_sufficientBalance_deductsAmount() {
        Bidder bidder = new Bidder("bob", "pass", "bob@test.com", "Bob", 5_000_000);
        assertTrue(bidder.pay(2_000_000));
        assertEquals(3_000_000, bidder.getBalance(), 0.01);
    }

    @Test
    @DisplayName("deposit() cộng đúng số dư")
    void deposit_addsToBalance() {
        Bidder bidder = new Bidder("carol", "pass", "carol@test.com", "Carol", 1_000_000);
        bidder.deposit(500_000);
        assertEquals(1_500_000, bidder.getBalance(), 0.01);
    }

    @Test
    @DisplayName("refund() cộng lại số tiền bị trừ")
    void refund_restoresBalance() {
        Bidder bidder = new Bidder("dave", "pass", "dave@test.com", "Dave", 3_000_000);
        bidder.pay(1_000_000);       // balance = 2tr
        bidder.refund(1_000_000);    // hoàn lại → balance = 3tr
        assertEquals(3_000_000, bidder.getBalance(), 0.01);
    }

    @Test
    @DisplayName("Bidder mặc định isActive = true")
    void newBidder_isActiveByDefault() {
        Bidder bidder = new Bidder("eve", "pass", "eve@test.com", "Eve", 1_000_000);
        assertTrue(bidder.isActive());
    }

    @Test
    @DisplayName("setActive(false) khóa tài khoản")
    void setActive_false_disablesAccount() {
        Bidder bidder = new Bidder("frank", "pass", "frank@test.com", "Frank", 1_000_000);
        bidder.setActive(false);
        assertFalse(bidder.isActive());
    }
}
