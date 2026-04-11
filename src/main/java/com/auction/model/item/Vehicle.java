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
        // Xe: buoc gia toi thieu 500,000VND
        double minIncrement = 500000;
        if (bidAmount < getCurrentPrice() + minIncrement) {
            System.out.println("Buoc gia toi thieu cho xe: 500,000 VND");
            return false;
        }
        return true;
    }

    public VehicleType getVehicleType() { return vehicleType; }
    public String getBrand()            { return brand; }
    public int getYear()                { return year; }
    public int getMileage()             { return mileage; }
}
