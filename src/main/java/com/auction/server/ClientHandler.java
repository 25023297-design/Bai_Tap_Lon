package com.auction.server;

import com.auction.dao.AuctionDAO;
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
                case "GET_ALL_USERS" -> Response.ok(AuctionManager.getInstance().getUsers());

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

                // ── ITEM ──────────────────────────────────────────
                case "GET_ALL_ITEMS" -> Response.ok(AuctionManager.getInstance().getItems());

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
                    com.auction.model.item.Item.itemStatus status =
                        (com.auction.model.item.Item.itemStatus) req.getParams()[1];
                    itemDAO.updateStatus(itemId, status);
                    yield Response.ok();
                }

                case "DELETE_ITEM" -> {
                    String itemId = (String) req.getParams()[0];
                    boolean ok = itemDAO.delete(itemId);
                    yield ok ? Response.ok() : Response.fail("Không thể xóa item");
                }

                // ── AUCTION ───────────────────────────────────────
                case "GET_ALL_AUCTIONS"  -> Response.ok(AuctionManager.getInstance().getAuctions());
                case "GET_ACTIVE_AUCTIONS" -> Response.ok(auctionDAO.findActive());

                case "GET_AUCTIONS_BY_SELLER" -> {
                    String sellerId = (String) req.getParams()[0];
                    yield Response.ok(auctionDAO.findBySeller(sellerId));
                }

                case "ADD_AUCTION" -> {
                    Auction auction = (Auction) req.getParams()[0];
                    AuctionManager.getInstance().addAuction(auction);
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
                    yield Response.ok();
                }

                // ── BID ───────────────────────────────────────────
                case "PLACE_BID" -> {
                    BidTransaction bid = (BidTransaction) req.getParams()[0];
                    AuctionManager.getInstance().saveBid(bid);
                    yield Response.ok();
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

                default -> Response.fail("Action không hợp lệ: " + req.getAction());
            };
        } catch (Exception e) {
            e.printStackTrace();
            return Response.fail("Lỗi server: " + e.getMessage());
        }
    }
}
