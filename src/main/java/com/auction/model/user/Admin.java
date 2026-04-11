package com.auction.model.user;

public class Admin extends User{
    public Admin(String username, String password, String email, String fullName){
        super(username,password,email,fullName,Role.ADMIN);
    }

    @Override
    public void showMenu() {
        System.out.println(" MENU : ADMIN ");
        System.out.println("1. Xem tat ca nguoi dung");
        System.out.println("2. Khoa tai khoan");
        System.out.println("3. Mo khoa tai khoan");
        System.out.println("4. Xem tat ca phien dau gia");
        System.out.println("0. Dang xuat");
    }
    public void banUser(User user){
        user.setActive(false);
        System.out.println("Da khoa tai khoan " + user.getUsername());
    }
    public void unbanUser(User user){
        user.setActive(true);
        System.out.println("Da mo khoa tai khoan " + user.getUsername());
    }
    public String getInfo(){
        return super.getInfo();
    }
}
