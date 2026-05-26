package com.auction.server;

import com.auction.dao.AuctionDAO;
import com.auction.dao.AutoBidDAO;
import com.auction.dao.BidTransactionDAO;
import com.auction.dao.ItemDAO;
import com.auction.dao.UserDAO;
import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;

import java.io.*;
import java.net.Socket;
import java.util.List;

/**
 * Mỗi ClientHandler chạy trên 1 thread riêng, phục vụ 1 kết nối client.
 * Nhận Request → xử lý qua DAO / AuctionManager → gửi Response về.
 */
public class ClientHandler implements Runnable {

    private final Socket             socket;
    private final UserDAO            userDAO    = new UserDAO();
    private final ItemDAO            itemDAO    = new ItemDAO();
    private final AuctionDAO         auctionDAO = new AuctionDAO();
    private final AutoBidDAO         autoBidDAO = new AutoBidDAO();
    private final BidTransactionDAO  bidDAO     = new BidTransactionDAO();

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        System.out.println("[Server] Client kết nối: " + socket.getRemoteSocketAddress());
        try (
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream  in  = new ObjectInputStream(socket.getInputStream())
        ) {
            while (!socket.isClosed()) {
                Object obj = in.readObject();
                if (!(obj instanceof Request req)) break;

                Response resp = handle(req);
                out.writeObject(resp);
                out.flush();
                out.reset(); // tránh cache object cũ
            }
        } catch (EOFException | java.net.SocketException e) {
            // client ngắt kết nối bình thường
        } catch (Exception e) {
            System.err.println("[Server] Lỗi client handler: " + e.getMessage());
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
            System.out.println("[Server] Client ngắt kết nối: " + socket.getRemoteSocketAddress());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Dispatcher – ánh xạ action → xử lý
    // ─────────────────────────────────────────────────────────────
    private Response handle(Request req) {
        try {
            return switch (req.getAction()) {

                // ── AUTH ──────────────────────────────────────────
                // PING: kiểm tra kết nối còn sống không
                case "PING" -> { yield Response.ok("pong"); }

                case "LOGIN" -> {
                    String email = (String) req.getParams()[0];
                    String pass  = (String) req.getParams()[1];
                    User user = userDAO.login(email, pass);
                    if (user != null) yield Response.ok(user);
                    User found = userDAO.findByEmail(email);
                    if (found != null && !found.isActive())
                        yield Response.fail("Tài khoản đã bị khóa. Liên hệ Admin!");
                    yield Response.fail("Email hoặc mật khẩu không đúng!");
                }

                case "REGISTER" -> {
                    User user = (User) req.getParams()[0];
                    boolean ok = AuctionManager.getInstance().addUser(user);
                    yield ok ? Response.ok() : Response.fail("Email đã tồn tại!");
                }

                case "EMAIL_EXISTS" -> {
                    String email = (String) req.getParams()[0];
                    yield Response.ok(userDAO.emailExists(email));
                }

                case "RELOAD_USER" -> {
                    String email = (String) req.getParams()[0];
                    User user = AuctionManager.getInstance().reloadUser(email);
                    yield user != null ? Response.ok(user) : Response.fail("Không tìm thấy user");
                }

                // ── USER ──────────────────────────────────────────
                case "GET_ALL_USERS" -> Response.ok(userDAO.findAll());

                case "UPDATE_USER_STATUS" -> {
                    User user = (User) req.getParams()[0];
                    AuctionManager.getInstance().updateUserStatus(user);
                    yield Response.ok();
                }

                case "UPDATE_BALANCE" -> {
                    String userId    = (String) req.getParams()[0];
                    double newBalance = (double) req.getParams()[1];
                    new com.auction.dao.UserDAO().updateBalance(userId, newBalance);
                    yield Response.ok();
                }

                case "GET_USER_BALANCE" -> {
                    String userId = (String) req.getParams()[0];
                    com.auction.model.user.User dbUser = userDAO.findById(userId);
                    if (dbUser instanceof com.auction.model.user.Bidder dbBidder)
                        yield Response.ok(dbBidder.getBalance());
                    yield Response.fail("Không tìm thấy bidder.");
                }

                // ── ITEM ──────────────────────────────────────────
                case "GET_ALL_ITEMS" -> Response.ok(itemDAO.findAll());

                case "GET_ITEMS_BY_SELLER" -> {
                    String sellerId = (String) req.getParams()[0];
                    yield Response.ok(itemDAO.findBySeller(sellerId));
                }

                case "ADD_ITEM" -> {
                    Item item = (Item) req.getParams()[0];
                    AuctionManager.getInstance().addItem(item);
                    yield Response.ok();
                }

                case "UPDATE_ITEM" -> {
                    Item item = (Item) req.getParams()[0];
                    AuctionManager.getInstance().saveItem(item);
                    yield Response.ok();
                }

                case "UPDATE_ITEM_STATUS" -> {
                    String itemId = (String) req.getParams()[0];
                    com.auction.model.item.Item.ItemStatus status =
                            (com.auction.model.item.Item.ItemStatus) req.getParams()[1];
                    itemDAO.updateStatus(itemId, status);
                    yield Response.ok();
                }

                case "DELETE_ITEM" -> {
                    String itemId = (String) req.getParams()[0];
                    boolean ok = itemDAO.delete(itemId);
                    yield ok ? Response.ok() : Response.fail("Không thể xóa item");
                }

                // ── AUCTION ───────────────────────────────────────
                case "GET_ALL_AUCTIONS"  -> {
                    List<Auction> all = auctionDAO.findAll();
                    System.out.println("[DB] GET_ALL_AUCTIONS: " + all.size() + " phiên");
                    yield Response.ok(all);
                }
                case "GET_ACTIVE_AUCTIONS" -> Response.ok(auctionDAO.findActive());

                case "GET_AUCTIONS_BY_SELLER" -> {
                    String sellerId = (String) req.getParams()[0];
                    yield Response.ok(auctionDAO.findBySeller(sellerId));
                }

                case "ADD_AUCTION" -> {
                    Auction auction = (Auction) req.getParams()[0];
                    // addAuction đã gọi auctionDAO.insert() bên trong — không insert thêm
                    AuctionManager.getInstance().addAuction(auction);
                    System.out.println("[DB] ADD_AUCTION: " + auction.getId() + " đã ghi DB");
                    yield Response.ok();
                }

                case "UPDATE_AUCTION" -> {
                    Auction auction = (Auction) req.getParams()[0];
                    AuctionManager.getInstance().saveAuction(auction);
                    yield Response.ok();
                }

                case "UPDATE_AUCTION_STATUS" -> {
                    String auctionId = (String) req.getParams()[0];
                    Auction.AuctionStatus status = (Auction.AuctionStatus) req.getParams()[1];
                    auctionDAO.updateStatus(auctionId, status);
                    // Cập nhật object trong RAM để các client khác thấy ngay
                    Auction auc = AuctionManager.getInstance().findAuctionById(auctionId);
                    if (auc != null) auc.setStatus(status);
                    yield Response.ok();
                }

                // ── BID ───────────────────────────────────────────
                case "PLACE_BID" -> {
                    BidTransaction bid = (BidTransaction) req.getParams()[0];
                    AuctionManager.getInstance().saveBid(bid);
                    yield Response.ok();
                }

                // DO_PLACE_BID: client gửi (auctionId, bidderId, amount) lên server.
                // Server tìm Auction + Bidder trong RAM (có đủ currentLeader, AuctionManager),
                // gọi placeBid() đúng chỗ — refund, anti-sniping, ghi DB đều chạy đúng.
                // Trả về Response.ok(true/false) — client chỉ cần đọc kết quả.
                case "DO_PLACE_BID" -> {
                    String auctionId = (String) req.getParams()[0];
                    String bidderId  = (String) req.getParams()[1];
                    double amount    = (double) req.getParams()[2];

                    // Luôn load từ DB để đảm bảo data mới nhất (cross-machine)
                    Auction auc = auctionDAO.findById(auctionId);
                    if (auc == null) yield Response.fail("Không tìm thấy phiên đấu giá.");
                    if (auc.getStatus() != Auction.AuctionStatus.RUNNING)
                        yield Response.fail("Phiên đấu giá không còn đang diễn ra.");
                    if (amount <= auc.getCurrentHighestBid())
                        yield Response.fail("Giá phải cao hơn giá hiện tại " +
                                String.format("%,.0f đ", auc.getCurrentHighestBid()) + ".");

                    com.auction.model.user.User bidderUser = userDAO.findById(bidderId);
                    if (!(bidderUser instanceof com.auction.model.user.Bidder bidder))
                        yield Response.fail("Không tìm thấy bidder.");
                    if (bidder.getBalance() < amount)
                        yield Response.fail("Số dư không đủ.");

                    // Refund bidder cũ nếu có
                    String oldLeaderId = auc.getCurrentLeaderId();
                    if (oldLeaderId != null && !oldLeaderId.equals(bidderId)) {
                        com.auction.model.user.User oldLeader = userDAO.findById(oldLeaderId);
                        if (oldLeader instanceof com.auction.model.user.Bidder oldBidder) {
                            double prevBid = auc.getCurrentHighestBid();
                            oldBidder.setBalance(oldBidder.getBalance() + prevBid);
                            userDAO.updateBalance(oldLeaderId, oldBidder.getBalance());
                        }
                    }

                    // Trừ tiền bidder mới
                    bidder.setBalance(bidder.getBalance() - amount);
                    userDAO.updateBalance(bidderId, bidder.getBalance());

                    // Ghi bid vào DB
                    BidTransaction bid = new BidTransaction(bidderId, auctionId, amount);
                    bidDAO.markAllOutbid(auctionId);
                    bidDAO.insert(bid);

                    // Update auction trong DB
                    auc.setCurrentHighestBid(amount);
                    auc.setCurrentLeaderId(bidderId);
                    auctionDAO.update(auc);

                    // Sync RAM nếu có (optional, best-effort)
                    Auction ramAuc = AuctionManager.getInstance().findAuctionById(auctionId);
                    if (ramAuc != null) {
                        ramAuc.setCurrentHighestBid(amount);
                        ramAuc.setCurrentLeaderId(bidderId);
                    }

                    yield Response.ok(true);
                }

                case "GET_BIDS_BY_AUCTION" -> {
                    String auctionId = (String) req.getParams()[0];
                    yield Response.ok(bidDAO.findByAuction(auctionId));
                }

                case "GET_BIDS_BY_BIDDER" -> {
                    String bidderId = (String) req.getParams()[0];
                    yield Response.ok(bidDAO.findByBidder(bidderId));
                }

                case "MARK_ALL_OUTBID" -> {
                    String auctionId = (String) req.getParams()[0];
                    bidDAO.markAllOutbid(auctionId);
                    yield Response.ok();
                }

                case "MARK_WON" -> {
                    String auctionId = (String) req.getParams()[0];
                    String bidderId  = (String) req.getParams()[1];
                    bidDAO.markWon(auctionId, bidderId);
                    yield Response.ok();
                }

                // REGISTER_AUTO_BID: lưu config autobid vào DB (hoạt động cross-machine)
                case "REGISTER_AUTO_BID" -> {
                    String auctionId = (String) req.getParams()[0];
                    String bidderId  = (String) req.getParams()[1];
                    double maxBid    = (double) req.getParams()[2];
                    double increment = (double) req.getParams()[3];
                    boolean saved = autoBidDAO.upsert(auctionId, bidderId, maxBid, increment);
                    // Cũng đăng ký vào RAM để hoạt động ngay lập tức trên cùng máy
                    if (saved) AuctionManager.getInstance().registerAutoBid(auctionId, bidderId, maxBid, increment);
                    yield saved ? Response.ok(true) : Response.fail("Không lưu được autobid.");
                }

                // CANCEL_AUTO_BID: hủy trong DB lẫn RAM
                case "CANCEL_AUTO_BID" -> {
                    String auctionId = (String) req.getParams()[0];
                    String bidderId  = (String) req.getParams()[1];
                    autoBidDAO.deactivate(auctionId, bidderId);
                    AuctionManager.getInstance().cancelAutoBid(auctionId, bidderId);
                    yield Response.ok();
                }

                // CHECK_AUTO_BID: kiểm tra trong DB (cross-machine)
                case "CHECK_AUTO_BID" -> {
                    String auctionId = (String) req.getParams()[0];
                    String bidderId  = (String) req.getParams()[1];
                    boolean active = autoBidDAO.isActive(auctionId, bidderId);
                    yield Response.ok(active);
                }

                // GET_AUTO_BID_CONFIG: lấy config autobid từ DB
                case "GET_AUTO_BID_CONFIG" -> {
                    String auctionId = (String) req.getParams()[0];
                    String bidderId  = (String) req.getParams()[1];
                    double[] cfg = autoBidDAO.getConfig(auctionId, bidderId);
                    yield cfg != null ? Response.ok(cfg) : Response.fail("Không có autobid.");
                }

                default -> Response.fail("Action không hợp lệ: " + req.getAction());
            };
        } catch (Exception e) {
            e.printStackTrace();
            return Response.fail("Lỗi server: " + e.getMessage());
        }
    }
}