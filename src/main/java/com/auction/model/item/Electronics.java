package com.auction.model.item;

public class Electronics extends Item {

    public enum Condition {
        NEW,
        LIKE_NEW,
        USED
    }

    private String brand;
    private int warrantyMonths;
    private Condition condition;

    public Electronics(String name, String description, double startingPrice,
                       String sellerId, String brand,
                       int warrantyMonths, Condition condition) {
        super(name, description, startingPrice, sellerId);
        this.brand          = brand;
        this.warrantyMonths = warrantyMonths;
        this.condition      = condition;
    }

    @Override
    public String getCategoryInfo() {
        return "Hang: " + brand
                + " | Bao hanh: " + warrantyMonths + " thang"
                + " | Tinh trang: " + condition;
    }

    @Override
    public boolean isValidBid(double bidAmount) {
        double minPrice = getCurrentPrice() * 1.01;
        if (bidAmount < minPrice) {
            System.out.println("Gia toi thieu: " + (int) minPrice
                    + " (tang it nhat 1%)");
            return false;
        }
        return true;
    }

    public String getBrand()        { return brand; }
    public int getWarrantyMonths()  { return warrantyMonths; }
    public Condition getCondition() { return condition; }
}
