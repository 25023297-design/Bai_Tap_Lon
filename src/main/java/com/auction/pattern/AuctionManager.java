package com.auction.pattern;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.auction.storage.AuctionDataStorage;

public class AuctionManager {

    // Danh sách dữ liệu được bọc bởi Collections.synchronizedList để an toàn khi đa luồng add/remove
    private final List<Auction> auctions;
    private final List<User> users;
    private final List<Item> items;

    // private constructor: ngăn chặn khởi tạo từ bên ngoài
    private AuctionManager() {
        AuctionDataStorage.LoadedData data = AuctionDataStorage.loadData();

        auctions = Collections.synchronizedList(new ArrayList<>(data.getAuctions()));
        users    = Collections.synchronizedList(new ArrayList<>(data.getUsers()));
        items    = Collections.synchronizedList(new ArrayList<>(data.getItems()));

        System.out.println("AuctionManager khoi dong an toan!");
    }


    private static class SingletonHelper {
        private static final AuctionManager INSTANCE = new AuctionManager();
    }

    /**
     * Cách duy nhất để lấy đối tượng AuctionManager
     */
    public static AuctionManager getInstance() {
        return SingletonHelper.INSTANCE;
    }

    public void addAuction(Auction auction) {
        auctions.add(auction);
        saveData();
        System.out.println("Da them phien: " + auction.getId());
    }

    public void addUser(User user) {
        users.add(user);
        saveData();
        System.out.println("Da dang ky: " + user.getUsername());
    }

    public void addItem(Item item) {
        items.add(item);
        saveData();
        System.out.println("Da them san pham: " + item.getName());
    }

    public void printAllAuctions() {
        System.out.println("===== TAT CA PHIEN =====");
        // Lưu ý: Khi duyệt qua một synchronizedList, cần dùng khối synchronized trên list đó
        // để tránh ConcurrentModificationException nếu có luồng khác đang ghi dữ liệu.
        synchronized (auctions) {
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
    }
    public Item findItemById(String id) {
        synchronized (items) {
            for (Item item : items) {
                if (item.getId().equals(id)) {
                    return item;
                }
            }
        }
        return null;
    }

    public List<Auction> getAuctions() { return auctions; }
    public List<User> getUsers()       { return users; }
    public List<Item> getItems()       { return items; }

    public void saveData() {
        AuctionDataStorage.saveData(auctions, users, items);
    }

    public void resetForTesting() {
        auctions.clear();
        users.clear();
        items.clear();
    }
}