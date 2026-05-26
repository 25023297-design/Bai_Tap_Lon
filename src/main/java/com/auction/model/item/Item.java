package com.auction.model.item;

import com.auction.model.Entity;

public abstract class Item extends Entity {
    public enum ItemStatus{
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
    private ItemStatus status;

    public Item(String name, String description, double startingPrice, String sellerID){
        super();
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
        this.currentPrice = startingPrice;
        this.sellerID = sellerID;
        this.status = ItemStatus.PENDING;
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
    public ItemStatus getStatus()      { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }
    public void setName(String name)   { this.name = name; }


    public void setDescription(String description) { this.description = description; }
    public void setStartingPrice(double startingPrice) {
        this.startingPrice = startingPrice;
        this.currentPrice  = startingPrice;
    }

    // Lưu ảnh dạng byte[] — serialize qua mạng, lưu MEDIUMBLOB trong MySQL
    private byte[] imageData;
    public byte[] getImageData()              { return imageData; }
    public void   setImageData(byte[] data)   { this.imageData = data; }
}