package com.auction.model.user;

public class Admin extends User {
    public Admin(String username, String password, String email, String fullName) {
        super(username, password, email, fullName, Role.ADMIN);
    }

    @Override
    public void showMenu() {
        System.out.println(" MENU : ADMIN");
        System.out.println("1. Quản lý người dùng");
        System.out.println("2. Quản lý phiên đấu giá");
        System.out.println("3. Quản lý sản phẩm");
        System.out.println("0. Đăng xuất");
    }

    @Override
    public String getInfo() {
        return super.getInfo();
    }
}
