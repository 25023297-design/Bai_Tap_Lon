package com.auction.pattern;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * AuctionManager - Singleton Pattern (Thread-safe version)
 * Đã sửa lỗi tranh chấp (Race Condition) bằng phương pháp Bill Pugh Singleton.
 * Đồng thời bảo vệ các danh sách dữ liệu bằng Synchronized List để an toàn khi đa luồng.
 */
public class AuctionManager {

    // Danh sách dữ liệu được bọc bởi Collections.synchronizedList để an toàn khi đa luồng add/remove
    private final List<Auction> auctions;
    private final List<User> users;
    private final List<Item> items;

    // private constructor: ngăn chặn khởi tạo từ bên ngoài
    private AuctionManager() {
        auctions = Collections.synchronizedList(new ArrayList<>());
        users    = Collections.synchronizedList(new ArrayList<>());
        items    = Collections.synchronizedList(new ArrayList<>());
        System.out.println("AuctionManager khoi dong an toan!");
    }

    /**
     * Bill Pugh Singleton Implementation:
     * Tận dụng ClassLoader của Java để đảm bảo instance duy nhất được tạo ra một cách an toàn (thread-safe)
     * mà không cần dùng từ khóa synchronized tại getInstance(), giúp tối ưu hiệu năng.
     */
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

    public List<Auction> getAuctions() { return auctions; }
    public List<User> getUsers()       { return users; }
    public List<Item> getItems()       { return items; }

    /**
     * CHỈ dùng trong unit test.
     * Với cơ chế Bill Pugh, ta không nên set instance về null.
     * Cách an toàn hơn là xóa sạch dữ liệu trong các danh sách.
     */
    public void resetForTesting() {
        auctions.clear();
        users.clear();
        items.clear();
    }
}