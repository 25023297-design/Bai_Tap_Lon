package com.auction.model.user;

import com.auction.model.Entity;

public abstract class User extends Entity {
    public enum Role { BIDDER, SELLER, ADMIN }

    private String username;
    private String password;
    private String email;
    private String fullName;
    private boolean isActive = true;
    private Role role;

    public User(String username, String password, String email, String fullName, Role role) {
        super();
        this.username = username;
        this.password = password;
        this.email    = email;
        this.fullName = fullName;
        this.role     = role;
    }

    public abstract void showMenu();

    public boolean login(String inputPassword) {
        if (!isActive) {
            System.out.println("Tài khoản đã bị khóa!");
            return false;
        }
        return this.password.equals(inputPassword);
    }

    @Override
    public String getInfo() {
        return "[" + role + "] " + username + " - " + email
                + (isActive ? " (Đang hoạt động)" : " (Đã bị khóa)");
    }

    // Getters
    public String getUsername()  { return username; }
    public String getPassword()  { return password; }
    public String getEmail()     { return email; }
    public String getFullName()  { return fullName; }
    public Role   getRole()      { return role; }
    public boolean isActive()    { return isActive; }

    // Setters
    public void setActive(boolean active)  { this.isActive = active; }
    public void setEmail(String email)     { this.email = email; }
    public void setPassword(String pass)   { this.password = pass; }
}
