package com.auction.model.user;

public class Seller extends User {
    private int    totalItemListed;
    private double totalRevenue;

    public Seller(String username, String password, String email, String fullName) {
        super(username, password, email, fullName, Role.SELLER);
        this.totalRevenue     = 0;
        this.totalItemListed  = 0;
    }

    @Override
    public void showMenu() {
        System.out.println(" MENU : SELLER");
        System.out.println("1. Đăng sản phẩm mới");
        System.out.println("2. Xem sản phẩm của tôi");
        System.out.println("3. Xem doanh thu");
        System.out.println("0. Đăng xuất");
    }

    public void addItem()                   { totalItemListed++; }
    public void receivePayment(double amt)  { totalRevenue += amt; }

    @Override
    public String getInfo() {
        return super.getInfo()
                + " | Sản phẩm: " + totalItemListed
                + " | Doanh thu: " + (long) totalRevenue;
    }

    public double getTotalRevenue()    { return totalRevenue; }
    public int    getTotalItemListed() { return totalItemListed; }

    // Setters cần cho DB restore
    public void setTotalRevenue(double v)    { this.totalRevenue = v; }
    public void setTotalItemListed(int v)    { this.totalItemListed = v; }
}
