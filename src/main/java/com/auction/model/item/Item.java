package com.auction.model.item;

import com.auction.model.Entity;

public abstract class Item extends Entity {
    public enum itemStatus{
        PENDING,
        ACTIVE,
        SOLD,
        UNSOLD,
        REMOVED,
    }
    private String name;
    private String description;
    private double startingPrice;
    private double currentPrice;
    private String sellerID;
    private itemStatus status;

    public Item(String name, String description, double startingPrice, String sellerID){
        super();
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
        this.currentPrice = startingPrice;
        this.sellerID = sellerID;
        this.status = itemStatus.PENDING;
    }

    public abstract String getCategoryInfo();
    public abstract boolean isValidBid(double bidAmount);

    public void updatePrice(double newPrice){
        if (newPrice <= currentPrice){
            System.out.println("Gia moi phai cao hon " + currentPrice);
            return;
        }
        this.currentPrice = newPrice;
    }

    public String getInfo(){
        return "[" + getClass().getSimpleName() + "]" + name
                + " | Gia khoi diem: " + (long) startingPrice
                + " | Gia hien tai: " + (long) currentPrice
                + " | Trang thai: " + status;
    }

    public String getName()            { return name; }
    public String getDescription()     { return description; }
    public String getSellerID()        { return sellerID; }
    public double getStartingPrice()   { return startingPrice; }
    public double getCurrentPrice()    { return currentPrice; }
    public itemStatus getStatus()      { return status; }
    public void setStatus(itemStatus status) { this.status = status; }
    public void setName(String name)   { this.name = name; }

    // FIX: thêm setter để SellerController có thể sửa đầy đủ thông tin
    public void setDescription(String description) { this.description = description; }
    public void setStartingPrice(double startingPrice) {
        this.startingPrice = startingPrice;
        this.currentPrice  = startingPrice;
    }
    // FIX: lưu đường dẫn ảnh minh họa
    private String imagePath;
    public String getImagePath()            { return imagePath; }
    public void   setImagePath(String path) { this.imagePath = path; }
}