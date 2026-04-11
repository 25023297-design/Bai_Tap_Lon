package com.auction.model.user;

import com.auction.model.Entity;

public abstract class User extends Entity {
    public enum Role {
        //Cac role co dinh cua user
        BIDDER,
        SELLER,
        ADMIN
    }
    private String username;
    private String password;
    private String email;
    private String fullName;
    private boolean isActive = true;
    private Role role;

    public User(String username,String password,String email,String fullName, Role role){
        super();
        this.username = username;
        this.password = password;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }
    public abstract void showMenu();
    public boolean login (String inputPassword){
        if (!isActive){
            System.out.println("Tai khoan cua quy khach da bi khoa");
            return false;
        }
        if (this.password.equals(inputPassword)){
            System.out.println("Thong bao: Dang nhap thanh cong");
            System.out.println("Xin chao " + fullName);
            return true;
        } else {
            System.out.println("Thong bao: Nhap sai mat khau");
            return false;
        }
    }
    public String getInfo(){
        if (isActive) {
            return "[" + role + "]" + username + " - " + email + "(Dang hoat dong)";
        } else {
            return "[" + role + "]" + username + " - " + email + "(Da bi khoa)";
        }
    }
    //Getter: Cac thuoc tinh khong cho thay doi
    public String getUsername() {return username;}
    public String getEmail() {return email;}
    public String getFullName() {return fullName;}
    public Role getRole() {return role;}
    public boolean isActive() {return isActive;}

    //Setter: Cac thuoc tinh duoc thay doi
    public void setActive(boolean active) {this.isActive = active;}
    public void setEmail(String email) {this.email = email;}
}
