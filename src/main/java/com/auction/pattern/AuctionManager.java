package com.auction.pattern;

import com.auction.dao.AuctionDAO;
import com.auction.dao.BidTransactionDAO;
import com.auction.dao.ItemDAO;
import com.auction.dao.UserDAO;
import com.auction.database.DatabaseManager;
import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Singleton quản lý toàn bộ dữ liệu runtime.
 * Load từ MySQL khi khởi động, persist sau mỗi thao tác quan trọng.
 */
public class AuctionManager {

    private final List<Auction> auctions;
    private final List<User>    users;
    private final List<Item>    items;

    private final AuctionDAO         auctionDAO  = new AuctionDAO();
    private final UserDAO            userDAO     = new UserDAO();
    private final ItemDAO            itemDAO     = new ItemDAO();
    private final BidTransactionDAO  bidDAO      = new BidTransactionDAO();

    private AuctionManager() {
        // Khởi tạo DB schema trước khi load
        DatabaseManager.getInstance();

        auctions = Collections.synchronizedList(new ArrayList<>(auctionDAO.findAll()));
        users    = Collections.synchronizedList(new ArrayList<>(userDAO.findAll()));
        items    = Collections.synchronizedList(new ArrayList<>(itemDAO.findAll()));

        System.out.println("✅ AuctionManager khởi động: "
                + users.size() + " users, "
                + items.size() + " items, "
                + auctions.size() + " auctions.");
    }

    private static class SingletonHelper {
        private static final AuctionManager INSTANCE = new AuctionManager();
    }

    public static AuctionManager getInstance() {
        return SingletonHelper.INSTANCE;
    }

    // ─────────────────────────────────────────────────────────────────
    // ADD – thêm vào RAM + persist MySQL
    // ─────────────────────────────────────────────────────────────────
    public void addAuction(Auction auction) {
        auctions.add(auction);
        auctionDAO.insert(auction);
    }

    public boolean addUser(User user) {
        if (userDAO.emailExists(user.getEmail())) return false;
        users.add(user);
        return userDAO.insert(user);
    }

    public void addItem(Item item) {
        items.add(item);
        itemDAO.insert(item);
    }

    // ─────────────────────────────────────────────────────────────────
    // PERSIST – cập nhật MySQL sau thay đổi runtime
    // ─────────────────────────────────────────────────────────────────
    public void saveAuction(Auction auction) {
        auctionDAO.update(auction);
    }

    public void saveItem(Item item) {
        itemDAO.updateItem(item);
    }

    public void persistBalance(Bidder bidder) {
        userDAO.updateBalance(bidder.getId(), bidder.getBalance());
    }

    public void persistSeller(Seller seller) {
        userDAO.updateRevenue(seller.getId(), seller.getTotalRevenue(), seller.getTotalItemListed());
    }

    public void saveBid(BidTransaction bid) {
        bidDAO.insert(bid);
    }

    /** Dùng cho AdminController: ban/unban user */
    public void updateUserStatus(User user) {
        userDAO.updateStatus(user.getId(), user.isActive());
    }

    // ─────────────────────────────────────────────────────────────────
    // FIND helpers
    // ─────────────────────────────────────────────────────────────────
    public Item findItemById(String id) {
        synchronized (items) {
            return items.stream().filter(i -> i.getId().equals(id)).findFirst().orElse(null);
        }
    }

    public User findUserById(String id) {
        synchronized (users) {
            return users.stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
        }
    }

    public Auction findAuctionById(String id) {
        synchronized (auctions) {
            return auctions.stream().filter(a -> a.getId().equals(id)).findFirst().orElse(null);
        }
    }

    /** Reload fresh từ DB (dùng sau login để đảm bảo data mới nhất) */
    public User reloadUser(String email) {
        User fresh = userDAO.findByEmail(email);
        if (fresh == null) return null;
        synchronized (users) {
            users.removeIf(u -> u.getEmail().equals(email));
            users.add(fresh);
        }
        return fresh;
    }

    // ─────────────────────────────────────────────────────────────────
    // Getters
    // ─────────────────────────────────────────────────────────────────
    public List<Auction> getAuctions() { return auctions; }
    public List<User>    getUsers()    { return users; }
    public List<Item>    getItems()    { return items; }

    /** Chỉ dùng trong unit test */
    public void resetForTesting() {
        auctions.clear();
        users.clear();
        items.clear();
    }
}
