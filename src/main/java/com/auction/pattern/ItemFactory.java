package com.auction.pattern;

import com.auction.model.item.*;

public class ItemFactory {

    /** Tạo item với giá trị mặc định (dùng khi không có form chi tiết) */
    public static Item createItem(String type, String name, String description,
                                  double price, String sellerId) {
        return switch (type.toLowerCase()) {
            case "electronics" -> new Electronics(name, description, price, sellerId,
                    "Chưa rõ", 12, Electronics.Condition.NEW);
            case "art"         -> new Art(name, description, price, sellerId,
                    "Chưa rõ", 2024, "Chưa rõ", false);
            case "vehicle"     -> new Vehicle(name, description, price, sellerId,
                    Vehicle.VehicleType.CAR, "Chưa rõ", 2024, 0);
            default -> throw new IllegalArgumentException("Loại không hợp lệ: " + type);
        };
    }

    /** FIX: Tạo Electronics với thông tin chi tiết đầy đủ từ form */
    public static Item createElectronics(String name, String description, double price,
                                         String sellerId, String brand, int warrantyMonths,
                                         Electronics.Condition condition) {
        return new Electronics(name, description, price, sellerId, brand, warrantyMonths, condition);
    }

    /** FIX: Tạo Art với thông tin chi tiết đầy đủ từ form */
    public static Item createArt(String name, String description, double price,
                                 String sellerId, String artist, int year,
                                 String medium, boolean certified) {
        return new Art(name, description, price, sellerId, artist, year, medium, certified);
    }

    /** FIX: Tạo Vehicle với thông tin chi tiết đầy đủ từ form */
    public static Item createVehicle(String name, String description, double price,
                                     String sellerId, Vehicle.VehicleType type,
                                     String brand, int year, int mileage) {
        return new Vehicle(name, description, price, sellerId, type, brand, year, mileage);
    }
}