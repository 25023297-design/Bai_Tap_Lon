package com.auction.pattern;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.User;

import java.util.ArrayList;
import java.util.List;

public class AuctionManager {

    // Singleton: biến lưu instance duy nhất
    private static AuctionManager instance = null;

    private List<Auction> auctions;
    private List<User> users;
    private List<Item> items;

    // private: không ai new AuctionManager() từ bên ngoài được
    private AuctionManager() {
        auctions = new ArrayList<>();
        users    = new ArrayList<>();
        items    = new ArrayList<>();
        System.out.println("AuctionManager khởi động!");
    }

    // Cách duy nhất để lấy AuctionManager
    public static AuctionManager getInstance() {
        if (instance == null) {
            instance = new AuctionManager();
        }
        return instance;
    }

    public void addAuction(Auction auction) {
        auctions.add(auction);
        System.out.println("Đã thêm phiên: " + auction.getId());
    }

    public void addUser(User user) {
        users.add(user);
        System.out.println("Đã đăng ký: " + user.getUsername());
    }

    public void addItem(Item item) {
        items.add(item);
        System.out.println("Đã thêm sản phẩm: " + item.getName());
    }

    public void printAllAuctions() {
        System.out.println("===== TẤT CẢ PHIÊN =====");
        if (auctions.isEmpty()) {
            System.out.println("Chưa có phiên nào.");
            return;
        }
        for (Auction a : auctions) {
            System.out.println("- Phiên " + a.getId()
                    + " | " + a.getStatus()
                    + " | Giá: " + a.getCurrentHighestBid());
        }
    }

    public List<Auction> getAuctions() { return auctions; }
    public List<User> getUsers()       { return users; }
    public List<Item> getItems()       { return items; }
}
