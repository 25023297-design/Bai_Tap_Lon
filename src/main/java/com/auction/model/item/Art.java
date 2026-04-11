package com.auction.model.item;

public class Art extends Item {

    private String artist;
    private int yearCreated;
    private String medium;
    private boolean certified;

    public Art(String name, String description, double startingPrice,
               String sellerId, String artist, int yearCreated,
               String medium, boolean certified) {
        super(name, description, startingPrice, sellerId);
        this.artist      = artist;
        this.yearCreated = yearCreated;
        this.medium      = medium;
        this.certified   = certified;
    }

    @Override
    public String getCategoryInfo() {
        return "Nghệ sĩ: " + artist
                + " | Năm: " + yearCreated
                + " | Chất liệu: " + medium
                + " | Chứng nhận: " + (certified ? "Có" : "Không");
    }

    @Override
    public boolean isValidBid(double bidAmount) {
        // Có chứng nhận → tăng ít nhất 5%
        // Không chứng nhận → tăng ít nhất 1%
        double minRate  = certified ? 0.05 : 0.01;
        double minPrice = getCurrentPrice() * (1 + minRate);
        if (bidAmount < minPrice) {
            System.out.println("Giá tối thiểu: " + (int) minPrice
                    + " (tăng ít nhất " + (int)(minRate * 100) + "%)");
            return false;
        }
        return true;
    }

    public String getArtist()    { return artist; }
    public int getYearCreated()  { return yearCreated; }
    public String getMedium()    { return medium; }
    public boolean isCertified() { return certified; }
}
