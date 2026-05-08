package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.User;

import java.util.ArrayList;
import java.util.List;

public class AuctionManager {

    // Singleton: biến lưu instance duy nhất — volatile để đảm bảo thread-safe
    private static volatile AuctionManager instance = null;

    private List<Auction> auctions;
    private List<User> users;
    private List<Item> items;

    // private: không ai new AuctionManager() từ bên ngoài được
    private AuctionManager() {
        auctions = new ArrayList<>();
        users    = new ArrayList<>();
        items    = new ArrayList<>();
        System.out.println("AuctionManager khoi dong!");
    }

    // Cách duy nhất để lấy AuctionManager — thread-safe với double-checked locking
    public static AuctionManager getInstance() {
        if (instance == null) {
            synchronized (AuctionManager.class) {
                if (instance == null) {
                    instance = new AuctionManager();
                }
            }
        }
        return instance;
    }

    public void addAuction(Auction auction) {
        auctions.add(auction);
        System.out.println("Da them phien: " + auction.getId());
    }

    public void addUser(User user) {
        users.add(user);
        System.out.println("Da dang ky: " + user.getUsername());
    }

    public void addItem(Item item) {
        items.add(item);
        System.out.println("Da them san pham: " + item.getName());
    }

    public void printAllAuctions() {
        System.out.println("===== TAT CA PHIEN =====");
        if (auctions.isEmpty()) {
            System.out.println("Chua co phien nao.");
            return;
        }
        for (Auction a : auctions) {
            System.out.println("- Phien " + a.getId()
                    + " | " + a.getStatus()
                    + " | Gia: " + a.getCurrentHighestBid());
        }
    }

    public List<Auction> getAuctions() { return auctions; }
    public List<User> getUsers()       { return users; }
    public List<Item> getItems()       { return items; }
}