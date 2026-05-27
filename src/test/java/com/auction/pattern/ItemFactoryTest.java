package com.auction.pattern;

import com.auction.model.item.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class ItemFactoryTest {

    @Test
    @DisplayName("createItem('electronics') trả về Electronics")
    void createItem_electronics_returnsElectronics() {
        Item item = ItemFactory.createItem("electronics", "Laptop", "desc", 10_000_000, "seller-1");
        assertInstanceOf(Electronics.class, item);
        assertEquals("Laptop", item.getName());
        assertEquals(10_000_000, item.getStartingPrice(), 0.01);
    }

    @Test
    @DisplayName("createItem('art') trả về Art")
    void createItem_art_returnsArt() {
        Item item = ItemFactory.createItem("art", "Painting", "desc", 5_000_000, "seller-1");
        assertInstanceOf(Art.class, item);
    }

    @Test
    @DisplayName("createItem('vehicle') trả về Vehicle")
    void createItem_vehicle_returnsVehicle() {
        Item item = ItemFactory.createItem("vehicle", "Toyota", "desc", 300_000_000, "seller-1");
        assertInstanceOf(Vehicle.class, item);
    }

    @Test
    @DisplayName("createItem với type không hợp lệ ném IllegalArgumentException")
    void createItem_invalidType_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> ItemFactory.createItem("unknown", "X", "desc", 1_000_000, "seller-1"));
    }

    @Test
    @DisplayName("createElectronics tạo đúng thông tin chi tiết")
    void createElectronics_withDetails_correctFields() {
        Item item = ItemFactory.createElectronics("iPhone", "desc", 20_000_000,
                "seller-1", "Apple", 24, Electronics.Condition.NEW);
        assertInstanceOf(Electronics.class, item);
        Electronics e = (Electronics) item;
        assertEquals("Apple", e.getBrand());
        assertEquals(24, e.getWarrantyMonths());
        assertEquals(Electronics.Condition.NEW, e.getCondition());
    }

    @Test
    @DisplayName("Item mới tạo có trạng thái PENDING")
    void newItem_statusIsPending() {
        Item item = ItemFactory.createItem("art", "Sculpture", "desc", 3_000_000, "seller-2");
        assertEquals(Item.ItemStatus.PENDING, item.getStatus());
    }

    @Test
    @DisplayName("isValidBid Electronics - giá phải tăng ít nhất 1%")
    void electronics_isValidBid_requiresOnePercentIncrease() {
        Electronics e = (Electronics) ItemFactory.createItem("electronics",
                "TV", "desc", 10_000_000, "seller-1");
        // 1% của 10tr = 100k → bid 10.05tr hợp lệ
        assertTrue(e.isValidBid(10_100_001));
        // bid bằng giá hiện tại → không hợp lệ
        assertFalse(e.isValidBid(10_000_000));
    }
}
