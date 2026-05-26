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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

    // Registry auto-bid: auctionId → list AutoBidObserver đang hoạt động
    // ConcurrentHashMap để thread-safe khi nhiều ClientHandler truy cập đồng thời
    private final Map<String, List<com.auction.pattern.AutoBidObserver>> autoBidRegistry
            = new ConcurrentHashMap<>();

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
        // CHỈ update fields — KHÔNG replace object trong RAM.
        // Nếu replace, object mới (từ client) sẽ mất: observers, currentLeader, bidHistory đang sống.
        // Hậu quả: DO_PLACE_BID sau đó lấy object "chết" → currentHighestBid sai → placeBid từ chối.
        synchronized (auctions) {
            for (Auction existing : auctions) {
                if (existing.getId().equals(auction.getId())) {
                    existing.setCurrentHighestBid(auction.getCurrentHighestBid());
                    existing.setCurrentLeaderId(auction.getCurrentLeaderId());
                    existing.setEndTime(auction.getEndTime());
                    existing.setStatus(auction.getStatus());
                    break;
                }
            }
        }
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
    // ─────────────────────────────────────────────────────────────────
    public List<Auction> getAuctions() { return auctions; }
    public List<User>    getUsers()    { return users; }
    public List<Item>    getItems()    { return items; }

    // ─────────────────────────────────────────────────────────────────
    // AUTO-BID registry
    // ─────────────────────────────────────────────────────────────────

    /**
     * Đăng ký auto-bid cho một bidder trong một phiên.
     * Nếu bidder đã có auto-bid trong phiên đó → hủy cái cũ, tạo cái mới.
     *
     * @return AutoBidEntry đã đăng ký (để client lưu lại nếu cần)
     */
    public com.auction.pattern.AutoBidEntry registerAutoBid(
            String auctionId, String bidderId, double maxBid, double increment) {

        Auction auction = findAuctionById(auctionId);
        if (auction == null) return null;

        // Hủy auto-bid cũ của bidder này trong phiên (nếu có)
        cancelAutoBid(auctionId, bidderId);

        com.auction.pattern.AutoBidEntry entry =
                new com.auction.pattern.AutoBidEntry(bidderId, auctionId, maxBid, increment);
        com.auction.pattern.AutoBidObserver observer =
                new com.auction.pattern.AutoBidObserver(entry, auction);

        auction.addObserver(observer);

        autoBidRegistry.computeIfAbsent(auctionId, k ->
                Collections.synchronizedList(new ArrayList<>())).add(observer);

        System.out.printf("[AutoBid-Registry] Đăng ký: bidder=%s auction=%s max=%.0f incr=%.0f%n",
                bidderId, auctionId, maxBid, increment);

        // Kiểm tra ngay: nếu hiện tại không phải mình đang dẫn đầu
        // thì fire auto-bid luôn mà không cần chờ người khác bid thêm
        String currentLeader = auction.getCurrentLeaderId();
        double currentHighest = auction.getCurrentHighestBid();
        boolean notLeading = currentLeader == null || !currentLeader.equals(bidderId);
        if (notLeading && auction.getStatus() == Auction.AuctionStatus.RUNNING) {
            double nextBid = currentHighest + increment;
            if (nextBid <= maxBid) {
                User bidderUser = findUserById(bidderId);
                if (bidderUser instanceof Bidder bidder) {
                    System.out.printf("[AutoBid-Registry] Fire ngay: bidder=%s amount=%.0f%n",
                            bidderId, nextBid);
                    auction.placeBidInternal(bidderId, nextBid, bidder, true);
                }
            }
        }

        return entry;
    }

    /**
     * Hủy auto-bid của một bidder trong một phiên.
     */
    public void cancelAutoBid(String auctionId, String bidderId) {
        List<com.auction.pattern.AutoBidObserver> list = autoBidRegistry.get(auctionId);
        if (list == null) return;
        Auction auction = findAuctionById(auctionId);
        list.removeIf(obs -> {
            if (obs.getEntry().getBidderId().equals(bidderId)) {
                obs.getEntry().deactivate();
                if (auction != null) auction.removeObserver(obs);
                System.out.printf("[AutoBid-Registry] Hủy: bidder=%s auction=%s%n",
                        bidderId, auctionId);
                return true;
            }
            return false;
        });
    }

    /**
     * Kiểm tra bidder có đang auto-bid trong phiên không.
     */
    public boolean hasAutoBid(String auctionId, String bidderId) {
        List<com.auction.pattern.AutoBidObserver> list = autoBidRegistry.get(auctionId);
        if (list == null) return false;
        return list.stream().anyMatch(o ->
                o.getEntry().getBidderId().equals(bidderId) && o.getEntry().isActive());
    }

    /** Chỉ dùng trong unit test */
    public void resetForTesting() {
        auctions.clear();
        users.clear();
        items.clear();
    }
}