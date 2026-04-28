package com.auction.model.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Bidder - Kiểm tra người đặt giá")
public class BidderTest {

    private Bidder bidder;

    // Chạy trước MỖI test — tạo bidder mới để tránh test ảnh hưởng nhau
    @BeforeEach
    void setUp() {
        bidder = new Bidder("nguyen_vt", "pass123",
                "nguyen@email.com", "Nguyễn Văn Tâm", 50000000);
    }

    // ── LOGIN ──────────────────────────────────────────────────────────
    @Test
    @DisplayName("Đăng nhập đúng mật khẩu → true")
    void login_correctPassword_returnsTrue() {
        assertTrue(bidder.login("pass123"));
    }

    @Test
    @DisplayName("Đăng nhập sai mật khẩu → false")
    void login_wrongPassword_returnsFalse() {
        assertFalse(bidder.login("saimatkhau"));
    }

    @Test
    @DisplayName("Đăng nhập khi tài khoản bị khóa → false")
    void login_accountLocked_returnsFalse() {
        bidder.setActive(false);
        assertFalse(bidder.login("pass123"));
    }

    // ── PAY ───────────────────────────────────────────────────────────
    @Test
    @DisplayName("Thanh toán đủ tiền → true và trừ đúng số dư")
    void pay_sufficientBalance_returnsTrueAndDeductsBalance() {
        boolean result = bidder.pay(20000000);
        assertTrue(result);
        assertEquals(30000000, bidder.getBalance());
    }

    @Test
    @DisplayName("Thanh toán nhiều hơn số dư → false và không trừ tiền")
    void pay_insufficientBalance_returnsFalseAndKeepsBalance() {
        boolean result = bidder.pay(60000000);
        assertFalse(result);
        assertEquals(50000000, bidder.getBalance()); // không đổi
    }

    @Test
    @DisplayName("Thanh toán đúng bằng số dư → true và còn 0")
    void pay_exactBalance_returnsTrueAndZeroBalance() {
        boolean result = bidder.pay(50000000);
        assertTrue(result);
        assertEquals(0, bidder.getBalance());
    }

    // ── DEPOSIT ───────────────────────────────────────────────────────
    @Test
    @DisplayName("Nạp tiền → cộng đúng vào số dư")
    void deposit_addsToBalance() {
        bidder.deposit(10000000);
        assertEquals(60000000, bidder.getBalance());
    }

    @Test
    @DisplayName("Nạp tiền nhiều lần → cộng đúng")
    void deposit_multipleTimes_accumulatesCorrectly() {
        bidder.deposit(5000000);
        bidder.deposit(5000000);
        assertEquals(60000000, bidder.getBalance());
    }

    // ── ROLE ──────────────────────────────────────────────────────────
    @Test
    @DisplayName("Role của Bidder phải là BIDDER")
    void bidder_hasCorrectRole() {
        assertEquals(User.Role.BIDDER, bidder.getRole());
    }

    // ── GETINFO ───────────────────────────────────────────────────────
    @Test
    @DisplayName("getInfo() chứa username và số dư")
    void getInfo_containsUsernameAndBalance() {
        String info = bidder.getInfo();
        assertTrue(info.contains("nguyen_vt"));
        assertTrue(info.contains("50000000"));
    }

    // ── ACTIVE ───────────────────────────────────────────────────────
    @Test
    @DisplayName("Tài khoản mặc định là đang hoạt động")
    void newBidder_isActiveByDefault() {
        assertTrue(bidder.isActive());
    }

    @Test
    @DisplayName("Khóa tài khoản → isActive = false")
    void setActive_false_accountIsLocked() {
        bidder.setActive(false);
        assertFalse(bidder.isActive());
    }
}
