package com.auction.model.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Seller - Kiểm tra người bán")
public class SellerTest {

    private Seller seller;

    @BeforeEach
    void setUp() {
        seller = new Seller("shop_abc", "shop789",
                "shop@email.com", "Cửa hàng ABC");
    }

    @Test
    @DisplayName("Mặc định: 0 sản phẩm, 0 doanh thu")
    void newSeller_hasZeroItemsAndRevenue() {
        assertEquals(0, seller.getTotalItemListed());
        assertEquals(0, seller.getTotalRevenue());
    }

    @Test
    @DisplayName("addItem() → tăng tổng sản phẩm lên 1")
    void addItem_incrementsTotalItems() {
        seller.addItem();
        assertEquals(1, seller.getTotalItemListed());
    }

    @Test
    @DisplayName("addItem() nhiều lần → đếm đúng")
    void addItem_multipleTimes_countsCorrectly() {
        seller.addItem();
        seller.addItem();
        seller.addItem();
        assertEquals(3, seller.getTotalItemListed());
    }

    @Test
    @DisplayName("receivePayment() → cộng đúng vào doanh thu")
    void receivePayment_addsToRevenue() {
        seller.receivePayment(10000000);
        assertEquals(10000000, seller.getTotalRevenue());
    }

    @Test
    @DisplayName("receivePayment() nhiều lần → tổng đúng")
    void receivePayment_multipleTimes_accumulatesCorrectly() {
        seller.receivePayment(10000000);
        seller.receivePayment(5000000);
        assertEquals(15000000, seller.getTotalRevenue());
    }

    @Test
    @DisplayName("Role của Seller phải là SELLER")
    void seller_hasCorrectRole() {
        assertEquals(User.Role.SELLER, seller.getRole());
    }

    @Test
    @DisplayName("Đăng nhập đúng mật khẩu → true")
    void login_correctPassword_returnsTrue() {
        assertTrue(seller.login("shop789"));
    }

    @Test
    @DisplayName("getInfo() chứa username và doanh thu")
    void getInfo_containsUsernameAndRevenue() {
        seller.receivePayment(5000000);
        String info = seller.getInfo();
        assertTrue(info.contains("shop_abc"));
        assertTrue(info.contains("5000000"));
    }
}
