package com.auction.model.item;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// ══════════════════════════════════════════════════════
//  ELECTRONICS TEST
// ══════════════════════════════════════════════════════
@DisplayName("Electronics - Kiểm tra quy tắc đặt giá đồ điện tử")
public class ElectronicsTest {

    private Electronics laptop;

    @BeforeEach
    void setUp() {
        laptop = new Electronics(
                "Laptop Dell XPS 15", "Laptop cao cấp",
                25000000, "seller-001",
                "Dell", 12, Electronics.Condition.NEW
        );
    }

    // ── isValidBid ────────────────────────────────────────────────────
    @Test
    @DisplayName("Giá tăng đúng 1% → hợp lệ")
    void isValidBid_exactlyOnePercent_returnsTrue() {
        // 25,000,000 * 1.01 = 25,250,000
        assertTrue(laptop.isValidBid(25250000));
    }

    @Test
    @DisplayName("Giá tăng hơn 1% → hợp lệ")
    void isValidBid_moreThanOnePercent_returnsTrue() {
        assertTrue(laptop.isValidBid(26000000));
    }

    @Test
    @DisplayName("Giá thấp hơn 1% → không hợp lệ")
    void isValidBid_lessThanOnePercent_returnsFalse() {
        // 25,100,000 < 25,250,000 → false
        assertFalse(laptop.isValidBid(25100000));
    }

    @Test
    @DisplayName("Giá bằng giá hiện tại → không hợp lệ")
    void isValidBid_sameAsCurrentPrice_returnsFalse() {
        assertFalse(laptop.isValidBid(25000000));
    }

    @Test
    @DisplayName("Giá thấp hơn giá hiện tại → không hợp lệ")
    void isValidBid_lowerThanCurrentPrice_returnsFalse() {
        assertFalse(laptop.isValidBid(20000000));
    }

    // ── updatePrice ───────────────────────────────────────────────────
    @Test
    @DisplayName("updatePrice() với giá cao hơn → cập nhật thành công")
    void updatePrice_higherPrice_updatesCurrentPrice() {
        laptop.updatePrice(30000000);
        assertEquals(30000000, laptop.getCurrentPrice());
    }

    @Test
    @DisplayName("updatePrice() với giá thấp hơn → không cập nhật")
    void updatePrice_lowerPrice_doesNotUpdate() {
        laptop.updatePrice(20000000);
        assertEquals(25000000, laptop.getCurrentPrice()); // không đổi
    }

    @Test
    @DisplayName("updatePrice() với giá bằng nhau → không cập nhật")
    void updatePrice_samePrice_doesNotUpdate() {
        laptop.updatePrice(25000000);
        assertEquals(25000000, laptop.getCurrentPrice());
    }

    // ── getInfo ───────────────────────────────────────────────────────
    @Test
    @DisplayName("getInfo() chứa tên và giá")
    void getInfo_containsNameAndPrice() {
        String info = laptop.getInfo();
        assertTrue(info.contains("Laptop Dell XPS 15"));
        assertTrue(info.contains("25000000"));
    }

    @Test
    @DisplayName("getCategoryInfo() chứa thông tin hãng và bảo hành")
    void getCategoryInfo_containsBrandAndWarranty() {
        String info = laptop.getCategoryInfo();
        assertTrue(info.contains("Dell"));
        assertTrue(info.contains("12"));
    }
}
