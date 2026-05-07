package com.auction.model.user;

public class Seller extends User{
    private int totalItemListed;
    private double totalRevenue;
    public Seller(String username, String password, String email, String fullName){
        super(username,password,email,fullName,Role.SELLER);
        this.totalRevenue = 0;
        this.totalItemListed = 0;
    }

    @Override
    public void showMenu() {
        System.out.println(" MENU : SELLER");
        System.out.println("1. Dang san pham moi");
        System.out.println("2. Xem san pham cua toi");
        System.out.println("3. Xem doanh thu");
        System.out.println("0. Dang xuat");
    }
    public void addItem(){
        totalItemListed ++;
    }
    public void receivePayment(double amount){
        totalRevenue += amount;
        System.out.println("Thong bao: Da nhan " + amount + " VND. Tong doanh thu: " + totalRevenue);
    }
    public String getInfo(){
        return super.getInfo() + " | Tong san pham cua toi: " + totalItemListed + " | Tong doanh thu: " + (long) totalRevenue;
    }
    public double getTotalRevenue() {return totalRevenue;}
    public int getTotalItemListed() {return totalItemListed;}
}