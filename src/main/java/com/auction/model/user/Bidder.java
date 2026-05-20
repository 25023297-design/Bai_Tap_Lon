package com.auction.model.user;

public class Bidder extends User {
    private double balance;

    public Bidder(String username, String password, String email, String fullName, double balance){
        super(username, password, email, fullName, Role.BIDDER);
        this.balance = balance;
    }

    @Override
    public void showMenu() {
        System.out.println(" MENU : BIDDER ");
        System.out.println("1. Xem danh sach phien dau gia");
        System.out.println("2. Dat gia");
        System.out.println("3. Xem lich su cua toi");
        System.out.println("4. Nap tien");
        System.out.println("0. Dang xuat");
    }

    public boolean pay(double amount){
        if (balance < amount){
            System.out.println("Thong bao: So du khong du");
            return false;
        }
        balance -= amount;
        System.out.println("Thong bao: Thanh toan thanh cong. So du: " + balance);
        return true;
    }

    public void deposit(double amount){
        balance += amount;
        System.out.println("Thong bao: Nap tien thanh cong. So du: " + balance);
    }

    public void refund(double amount) {
        this.balance += amount;
        System.out.println("Thong bao: Hoan lai " + amount + " VND. So du moi: " + balance);
    }

    public String getInfo(){
        return super.getInfo() + " | So du: " + (long) balance + " VND";
    }

    public double getBalance()          { return balance; }
    // FIX: setter để persist balance
    public void setBalance(double balance) { this.balance = balance; }
}