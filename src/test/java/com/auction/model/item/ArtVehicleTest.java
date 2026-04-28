package com.auction.model.item;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


@DisplayName("Art - Kiểm tra quy tắc đặt giá tác phẩm nghệ thuật")
class ArtTest {

    private Art certifiedArt;   //có chứng nhận tăng ít nhất 5%
    private Art uncertifiedArt; //k có chứng nhận tăng ít nhất 1%

    @BeforeEach
    void setUp() {
        certifiedArt = new Art(
                "Hoàng hôn trên biển", "Tranh sơn dầu",
                5000000, "seller-001",
                "Họa sĩ Minh Tuấn", 2023, "Sơn dầu", true
        );
        uncertifiedArt = new Art(
                "Phong cảnh làng quê", "Tranh màu nước",
                2000000, "seller-001",
                "Họa sĩ Lan", 2022, "Màu nước", false
        );
    }

    // ── Tranh có chứng nhận (tăng ít nhất 5%) ─────────────────────────
    @Test
    @DisplayName("Tranh có CN: tăng đúng 5% → hợp lệ")
    void certifiedArt_exactlyFivePercent_returnsTrue() {
        // 5,000,000 * 1.05 = 5,250,000
        assertTrue(certifiedArt.isValidBid(5250000));
    }

    @Test
    @DisplayName("Tranh có CN: tăng hơn 5% → hợp lệ")
    void certifiedArt_moreThanFivePercent_returnsTrue() {
        assertTrue(certifiedArt.isValidBid(6000000));
    }

    @Test
    @DisplayName("Tranh có CN: tăng chỉ 1% → không hợp lệ")
    void certifiedArt_onlyOnePercent_returnsFalse() {
        // 5,050,000 < 5,250,000 → false
        assertFalse(certifiedArt.isValidBid(5050000));
    }

    @Test
    @DisplayName("Tranh có CN: bằng giá hiện tại → không hợp lệ")
    void certifiedArt_samePrice_returnsFalse() {
        assertFalse(certifiedArt.isValidBid(5000000));
    }

    // ── Tranh không chứng nhận (tăng ít nhất 1%) ──────────────────────
    @Test
    @DisplayName("Tranh không CN: tăng đúng 1% → hợp lệ")
    void uncertifiedArt_onePercent_returnsTrue() {
        // 2,000,000 * 1.01 = 2,020,000
        assertTrue(uncertifiedArt.isValidBid(2020000));
    }

    @Test
    @DisplayName("Tranh không CN: tăng dưới 1% → không hợp lệ")
    void uncertifiedArt_lessThanOnePercent_returnsFalse() {
        assertFalse(uncertifiedArt.isValidBid(2010000));
    }


    @Test
    @DisplayName("isCertified() trả về đúng giá trị")
    void isCertified_returnsCorrectValue() {
        assertTrue(certifiedArt.isCertified());
        assertFalse(uncertifiedArt.isCertified());
    }

    @Test
    @DisplayName("getCategoryInfo() chứa tên nghệ sĩ")
    void getCategoryInfo_containsArtist() {
        assertTrue(certifiedArt.getCategoryInfo().contains("Họa sĩ Minh Tuấn"));
    }
}


@DisplayName("Vehicle - Kiểm tra quy tắc đặt giá xe cộ")
class VehicleTest {

    private Vehicle car;

    @BeforeEach
    void setUp() {
        car = new Vehicle(
                "Toyota Camry 2022", "Xe sedan hạng sang",
                800000000, "seller-001",
                Vehicle.VehicleType.CAR, "Toyota", 2022, 15000
        );
    }

    // ── isValidBid: bước giá tối thiểu 500,000 ────────────────────────
    @Test
    @DisplayName("Tăng đúng 500,000 → hợp lệ")
    void isValidBid_exactMinIncrement_returnsTrue() {
        // 800,000,000 + 500,000 = 800,500,000
        assertTrue(car.isValidBid(800500000));
    }

    @Test
    @DisplayName("Tăng hơn 500,000 → hợp lệ")
    void isValidBid_moreThanMinIncrement_returnsTrue() {
        assertTrue(car.isValidBid(801000000));
    }

    @Test
    @DisplayName("Tăng ít hơn 500,000 → không hợp lệ")
    void isValidBid_lessThanMinIncrement_returnsFalse() {
        // 800,100,000 < 800,500,000 → false
        assertFalse(car.isValidBid(800100000));
    }

    @Test
    @DisplayName("Bằng giá hiện tại → không hợp lệ")
    void isValidBid_samePrice_returnsFalse() {
        assertFalse(car.isValidBid(800000000));
    }

    @Test
    @DisplayName("Thấp hơn giá hiện tại → không hợp lệ")
    void isValidBid_lowerPrice_returnsFalse() {
        assertFalse(car.isValidBid(700000000));
    }


    @Test
    @DisplayName("getVehicleType() trả về đúng loại xe")
    void getVehicleType_returnsCorrectType() {
        assertEquals(Vehicle.VehicleType.CAR, car.getVehicleType());
    }

    @Test
    @DisplayName("getCategoryInfo() chứa thông tin hãng và năm")
    void getCategoryInfo_containsBrandAndYear() {
        String info = car.getCategoryInfo();
        assertTrue(info.contains("Toyota"));
        assertTrue(info.contains("2022"));
    }
}
