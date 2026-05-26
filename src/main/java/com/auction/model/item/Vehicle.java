package com.auction.model.item;

public class Vehicle extends Item {

    public enum VehicleType {
        CAR,         // o to
        MOTORCYCLE,  // xe may
        TRUCK        // xe tai
    }

    private VehicleType vehicleType;
    private String brand;
    private int year;
    private int mileage;

    public Vehicle(String name, String description, double startingPrice,
                   String sellerId, VehicleType vehicleType,
                   String brand, int year, int mileage) {
        super(name, description, startingPrice, sellerId);
        this.vehicleType = vehicleType;
        this.brand       = brand;
        this.year        = year;
        this.mileage     = mileage;
    }

    @Override
    public String getCategoryInfo() {
        return "Loai: " + vehicleType
                + " | Hang: " + brand
                + " | Nam: " + year
                + " | So km: " + mileage;
    }

    @Override
    public boolean isValidBid(double bidAmount) {
        // Chỉ cần giá cao hơn giá hiện tại là hợp lệ
        // (việc kiểm tra amount > currentHighestBid đã được xử lý trong Auction.placeBid)
        return bidAmount > getCurrentPrice();
    }

    public VehicleType getVehicleType() { return vehicleType; }
    public String getBrand()            { return brand; }
    public int getYear()                { return year; }
    public int getMileage()             { return mileage; }
}
