package com.auction.client;

import com.auction.dao.*;
import com.auction.model.*;
import com.auction.model.item.Item;
import com.auction.model.user.*;
import com.auction.pattern.AuctionManager;
import com.auction.server.Response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DirectClient – thay thế ServerClient.
 * Gọi thẳng DAO/DB thay vì qua socket.
 * Hoạt động đúng khi nhiều máy cùng chạy vì đều đọc/ghi cùng 1 MySQL Railway.
 */
public class DirectClient {

    private static DirectClient instance;

    private final UserDAO           userDAO    = new UserDAO();
    private final ItemDAO           itemDAO    = new ItemDAO();
    private final AuctionDAO        auctionDAO = new AuctionDAO();
    private final BidTransactionDAO bidDAO     = new BidTransactionDAO();
    private final AutoBidDAO        autoBidDAO = new AutoBidDAO();

    private DirectClient() {}

    public static synchronized DirectClient getInstance() {
        if (instance == null) instance = new DirectClient();
        return instance;
    }

    /** API giống hệt ServerClient.send() để không cần sửa controller */
    @SuppressWarnings("unchecked")
    public Response send(String action, Object... params) {
        try {
            return switch (action) {

                // ── AUTH ──────────────────────────────────────────────
                case "PING" -> Response.ok("pong");

                case "LOGIN" -> {
                    String email = (String) params[0];
                    String pass  = (String) params[1];
                    User user = userDAO.login(email, pass);
                    if (user != null) yield Response.ok(user);
                    User found = userDAO.findByEmail(email);
                    if (found != null && !found.isActive())
                        yield Response.fail("Tài khoản đã bị khóa. Liên hệ Admin!");
                    yield Response.fail("Email hoặc mật khẩu không đúng!");
                }

                case "REGISTER" -> {
                    User user = (User) params[0];
                    boolean ok = userDAO.emailExists(user.getEmail())
                            ? false
                            : (userDAO.insert(user));
                    yield ok ? Response.ok() : Response.fail("Email đã tồn tại!");
                }

                case "EMAIL_EXISTS" -> Response.ok(userDAO.emailExists((String) params[0]));

                case "RELOAD_USER" -> {
                    User u = userDAO.findByEmail((String) params[0]);
                    yield u != null ? Response.ok(u) : Response.fail("Không tìm thấy user");
                }

                // ── USER ──────────────────────────────────────────────
                case "GET_ALL_USERS" -> Response.ok(userDAO.findAll());

                case "UPDATE_USER_STATUS" -> {
                    User u = (User) params[0];
                    userDAO.updateStatus(u.getId(), u.isActive());
                    yield Response.ok();
                }

                case "UPDATE_BALANCE" -> {
                    userDAO.updateBalance((String) params[0], (double) params[1]);
                    yield Response.ok();
                }

                case "GET_USER_BALANCE" -> {
                    User u = userDAO.findById((String) params[0]);
                    if (u instanceof Bidder b) yield Response.ok(b.getBalance());
                    yield Response.fail("Không tìm thấy bidder.");
                }

                // ── ITEM ──────────────────────────────────────────────
                case "GET_ALL_ITEMS"       -> Response.ok(itemDAO.findAll());
                case "GET_ITEMS_BY_SELLER" -> Response.ok(itemDAO.findBySeller((String) params[0]));

                case "ADD_ITEM" -> {
                    itemDAO.insert((Item) params[0]);
                    yield Response.ok();
                }

                case "UPDATE_ITEM" -> {
                    itemDAO.updateItem((Item) params[0]);
                    yield Response.ok();
                }

                case "UPDATE_ITEM_STATUS" -> {
                    itemDAO.updateStatus((String) params[0], (Item.ItemStatus) params[1]);
                    yield Response.ok();
                }

                case "DELETE_ITEM" -> {
                    boolean ok = itemDAO.delete((String) params[0]);
                    yield ok ? Response.ok() : Response.fail("Không thể xóa item");
                }

                // ── AUCTION ───────────────────────────────────────────
                case "GET_ALL_AUCTIONS"     -> Response.ok(auctionDAO.findAll());
                case "GET_ACTIVE_AUCTIONS"  -> Response.ok(auctionDAO.findActive());
                case "GET_AUCTIONS_BY_SELLER" -> Response.ok(auctionDAO.findBySeller((String) params[0]));

                case "ADD_AUCTION" -> {
                    auctionDAO.insert((Auction) params[0]);
                    yield Response.ok();
                }

                case "UPDATE_AUCTION" -> {
                    auctionDAO.update((Auction) params[0]);
                    yield Response.ok();
                }

                case "UPDATE_AUCTION_STATUS" -> {
                    auctionDAO.updateStatus((String) params[0], (Auction.AuctionStatus) params[1]);
                    yield Response.ok();
                }

                // ── BID ───────────────────────────────────────────────
                case "PLACE_BID" -> {
                    bidDAO.insert((BidTransaction) params[0]);
                    yield Response.ok();
                }

                case "DO_PLACE_BID" -> {
                    String auctionId = (String) params[0];
                    String bidderId  = (String) params[1];
                    double amount    = (double) params[2];

                    Auction auc = auctionDAO.findById(auctionId);
                    if (auc == null) yield Response.fail("Không tìm thấy phiên đấu giá.");
                    if (auc.getStatus() != Auction.AuctionStatus.RUNNING)
                        yield Response.fail("Phiên đấu giá không còn đang diễn ra.");
                    if (amount <= auc.getCurrentHighestBid())
                        yield Response.fail("Giá phải cao hơn giá hiện tại "
                                + String.format("%,.0f đ", auc.getCurrentHighestBid()) + ".");

                    User bidderUser = userDAO.findById(bidderId);
                    if (!(bidderUser instanceof Bidder bidder))
                        yield Response.fail("Không tìm thấy bidder.");
                    if (bidder.getBalance() < amount)
                        yield Response.fail("Số dư không đủ.");

                    // Refund người dẫn đầu cũ
                    String oldLeaderId = auc.getCurrentLeaderId();
                    if (oldLeaderId != null && !oldLeaderId.equals(bidderId)) {
                        User oldLeader = userDAO.findById(oldLeaderId);
                        if (oldLeader instanceof Bidder oldBidder) {
                            userDAO.updateBalance(oldLeaderId,
                                    oldBidder.getBalance() + auc.getCurrentHighestBid());
                        }
                    }

                    // Trừ tiền người mới
                    userDAO.updateBalance(bidderId, bidder.getBalance() - amount);

                    // Ghi bid
                    bidDAO.markAllOutbid(auctionId);
                    bidDAO.insert(new BidTransaction(bidderId, auctionId, amount));

                    // Update auction
                    auc.setCurrentHighestBid(amount);
                    auc.setCurrentLeaderId(bidderId);
                    auctionDAO.update(auc);

                    yield Response.ok(true);
                }

                case "GET_BIDS_BY_AUCTION" -> Response.ok(bidDAO.findByAuction((String) params[0]));
                case "GET_BIDS_BY_BIDDER"  -> Response.ok(bidDAO.findByBidder((String) params[0]));

                case "MARK_ALL_OUTBID" -> {
                    bidDAO.markAllOutbid((String) params[0]);
                    yield Response.ok();
                }

                case "MARK_WON" -> {
                    bidDAO.markWon((String) params[0], (String) params[1]);
                    yield Response.ok();
                }

                // ── AUTO BID ──────────────────────────────────────────
                case "REGISTER_AUTO_BID" -> {
                    boolean ok = autoBidDAO.upsert(
                            (String) params[0], (String) params[1],
                            (double) params[2], (double) params[3]);
                    yield ok ? Response.ok(true) : Response.fail("Không lưu được autobid.");
                }

                case "CANCEL_AUTO_BID" -> {
                    autoBidDAO.deactivate((String) params[0], (String) params[1]);
                    yield Response.ok();
                }

                case "CHECK_AUTO_BID" -> {
                    boolean active = autoBidDAO.isActive((String) params[0], (String) params[1]);
                    yield Response.ok(active);
                }

                case "GET_AUTO_BID_CONFIG" -> {
                    double[] cfg = autoBidDAO.getConfig((String) params[0], (String) params[1]);
                    yield cfg != null ? Response.ok(cfg) : Response.fail("Không có autobid.");
                }

                default -> Response.fail("Action không hợp lệ: " + action);
            };
        } catch (Exception e) {
            e.printStackTrace();
            return Response.fail("Lỗi: " + e.getMessage());
        }
    }
}
