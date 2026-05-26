package com.auction.auctionsystem;

import com.auction.client.ServerClient;
import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.server.Response;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

public class AdminController {

    @FXML private Label statUsers;
    @FXML private Label statAuctions;
    @FXML private Label pageTitleLabel;
    @FXML private TextField searchField;
    @FXML private VBox userPane;
    @FXML private VBox auctionPane;
    @FXML private TableView<User>    userTable;
    @FXML private TableColumn<User, String> userNameCol;
    @FXML private TableColumn<User, String> userEmailCol;
    @FXML private TableColumn<User, String> userRoleCol;
    @FXML private TableColumn<User, String> userStatusCol;
    @FXML private TableColumn<User, String> userActionCol;
    @FXML private TableView<Auction> auctionTable;
    @FXML private TableColumn<Auction, String> aucIdCol;
    @FXML private TableColumn<Auction, String> aucItemCol;
    @FXML private TableColumn<Auction, String> aucSellerCol;
    @FXML private TableColumn<Auction, String> aucPriceCol;
    @FXML private TableColumn<Auction, String> aucStatusCol;
    @FXML private TableColumn<Auction, String> aucWinnerCol;
    @FXML private TableColumn<Auction, String> aucActionCol;

    // Sidebar nav buttons để highlight active
    @FXML private Button btnUsers;
    @FXML private Button btnAuctions;

    // Cache dữ liệu lấy từ server
    private List<User>    users;
    private List<Auction> auctions;
    private List<Item>    items;
    // Cache bids theo auctionId — fetch 1 lần cho toàn bộ bảng, tránh gọi server mỗi cell
    private Map<String, List<BidTransaction>> bidsCache = new HashMap<>();

    // Auto-refresh timer
    private Timeline refreshTimer;
    // Cache hash trạng thái auctions — tránh rebuild UI khi không có thay đổi
    private String lastAuctionHash = "";

    private static final String NAV_ACTIVE =
            "-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                    "-fx-background-radius: 8; -fx-padding: 10 14;" +
                    "-fx-cursor: hand; -fx-font-size: 12; -fx-alignment: CENTER_LEFT;";
    private static final String NAV_INACTIVE =
            "-fx-background-color: transparent; -fx-text-fill: #444;" +
                    "-fx-background-radius: 8; -fx-padding: 10 14;" +
                    "-fx-cursor: hand; -fx-font-size: 12; -fx-alignment: CENTER_LEFT;";

    @FXML
    public void initialize() {
        fetchAllData();
        setupUserTable();
        setupAuctionTable();
        refreshStats();
        loadUsers();
        updateNavHighlight("USERS");
        searchField.textProperty().addListener((obs, o, n) -> filterCurrentPane(n));

        // Auto-refresh mỗi 1 giây: kiểm tra thay đổi trên background thread
        // Chỉ update UI khi có thay đổi thực sự — tránh nhấp nháy
        refreshTimer = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                new Thread(() -> {
                    Response aResp = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
                    @SuppressWarnings("unchecked")
                    List<Auction> freshAuctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : auctions;

                    // Tự động chuyển trạng thái OPEN → RUNNING và RUNNING → FINISHED
                    boolean statusChanged = false;
                    for (Auction a : freshAuctions) {
                        if (a.getStatus() == Auction.AuctionStatus.OPEN
                                && a.getStartTime() != null
                                && java.time.LocalDateTime.now().isAfter(a.getStartTime())) {
                            a.setStatus(Auction.AuctionStatus.RUNNING);
                            ServerClient.getInstance().send("UPDATE_AUCTION_STATUS",
                                    a.getId(), Auction.AuctionStatus.RUNNING);
                            statusChanged = true;
                        } else if (a.getStatus() == Auction.AuctionStatus.RUNNING
                                && a.getEndTime() != null
                                && java.time.LocalDateTime.now().isAfter(a.getEndTime())) {
                            a.setStatus(Auction.AuctionStatus.FINISHED);
                            ServerClient.getInstance().send("UPDATE_AUCTION_STATUS",
                                    a.getId(), Auction.AuctionStatus.FINISHED);
                            statusChanged = true;
                        }
                    }

                    // Tạo hash trạng thái để kiểm tra thay đổi
                    StringBuilder sb = new StringBuilder();
                    for (Auction a : freshAuctions)
                        sb.append(a.getId()).append(a.getStatus()).append((long)a.getCurrentHighestBid()).append(";");
                    String newHash = sb.toString();
                    if (newHash.equals(lastAuctionHash) && !statusChanged) return;
                    lastAuctionHash = newHash;

                    // Có thay đổi → fetch đầy đủ và update UI
                    Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
                    Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
                    @SuppressWarnings("unchecked")
                    List<User>    freshUsers = uResp.isSuccess() ? (List<User>)    uResp.getData() : users;
                    @SuppressWarnings("unchecked")
                    List<Item>    freshItems = iResp.isSuccess() ? (List<Item>)    iResp.getData() : items;

                    Map<String, List<BidTransaction>> freshBidsCache = new HashMap<>();
                    for (Auction a : freshAuctions) {
                        Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", a.getId());
                        if (bResp.isSuccess()) {
                            @SuppressWarnings("unchecked")
                            List<BidTransaction> bids = (List<BidTransaction>) bResp.getData();
                            freshBidsCache.put(a.getId(), bids);
                        }
                    }

                    Platform.runLater(() -> {
                        users      = freshUsers;
                        auctions   = freshAuctions;
                        items      = freshItems;
                        bidsCache  = freshBidsCache;
                        refreshStats();
                        if (auctionPane.isVisible()) loadAuctions();
                        else if (userPane.isVisible()) loadUsers();
                    });
                }, "admin-refresh").start()
        ));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    /** Lấy toàn bộ dữ liệu từ Server một lần, kèm batch bids */
    @SuppressWarnings("unchecked")
    private void fetchAllData() {
        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
        Response aResp = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        users    = uResp.isSuccess() ? (List<User>)    uResp.getData() : List.of();
        auctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : List.of();
        items    = iResp.isSuccess() ? (List<Item>)    iResp.getData() : List.of();

        // Batch fetch bids cho tất cả auctions
        bidsCache = new HashMap<>();
        for (Auction a : auctions) {
            Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", a.getId());
            if (bResp.isSuccess()) {
                bidsCache.put(a.getId(), (List<BidTransaction>) bResp.getData());
            }
        }
    }

    /** Cập nhật highlight sidebar */
    private void updateNavHighlight(String active) {
        if (btnUsers    != null) btnUsers.setStyle("USERS".equals(active)    ? NAV_ACTIVE : NAV_INACTIVE);
        if (btnAuctions != null) btnAuctions.setStyle("AUCTIONS".equals(active) ? NAV_ACTIVE : NAV_INACTIVE);
    }

    @FXML private void handleLogout() {
        if (refreshTimer != null) refreshTimer.stop();
        navigate("/auctionsystem/login-view.fxml", 900, 600);
    }

    @FXML
    private void showUsers() {
        pageTitleLabel.setText("👥 Quản lý người dùng");
        show(userPane); hide(auctionPane);
        updateNavHighlight("USERS");
        fetchAllData(); loadUsers();
    }

    @FXML
    private void showAuctions() {
        pageTitleLabel.setText("🔨 Quản lý phiên đấu giá");
        show(auctionPane); hide(userPane);
        updateNavHighlight("AUCTIONS");
        fetchAllData(); loadAuctions();
    }

    private void setupUserTable() {
        userNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));
        userEmailCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        userRoleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRole().toString()));
        userStatusCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().isActive() ? "ACTIVE" : "LOCKED"));
        userStatusCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setStyle(""); return; }
                if ("ACTIVE".equals(val)) {
                    setText("● Hoạt động");
                    setStyle("-fx-text-fill: #1b7a34; -fx-font-weight: bold;");
                } else {
                    setText("● Bị khóa");
                    setStyle("-fx-text-fill: #c62828; -fx-font-weight: bold;");
                }
            }
        });

        userActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button banBtn   = new Button("🔒 Khóa");
            private final Button unbanBtn = new Button("🔓 Mở");
            private final HBox box = new HBox(6, banBtn, unbanBtn);
            {
                banBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");
                unbanBtn.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");

                banBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    u.setActive(false);
                    ServerClient.getInstance().send("UPDATE_USER_STATUS", u);
                    getTableView().refresh();
                    showInfo("Đã khóa tài khoản: " + u.getFullName());
                });
                unbanBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    u.setActive(true);
                    ServerClient.getInstance().send("UPDATE_USER_STATUS", u);
                    getTableView().refresh();
                    showInfo("Đã mở khóa tài khoản: " + u.getFullName());
                });
            }
            @Override protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    private void setupAuctionTable() {
        aucIdCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getId()));

        aucItemCol.setCellValueFactory(d -> {
            String itemId = d.getValue().getItemId();
            Item item = items.stream().filter(i -> i.getId().equals(itemId)).findFirst().orElse(null);
            return new SimpleStringProperty(item != null ? item.getName() : "ID: " + itemId);
        });

        aucSellerCol.setCellValueFactory(d ->
                new SimpleStringProperty(resolveUserName(d.getValue().getSellerId())));

        // Dùng bidsCache thay vì gọi server từng cell — không lag nữa
        aucPriceCol.setCellValueFactory(d -> {
            String aId = d.getValue().getId();
            double price = d.getValue().getCurrentHighestBid();
            List<BidTransaction> bids = bidsCache.get(aId);
            if (bids != null && !bids.isEmpty()) {
                price = bids.stream().mapToDouble(BidTransaction::getAmount).max().orElse(price);
            }
            return new SimpleStringProperty(String.format("%,.0f đ", price));
        });

        aucStatusCol.setCellValueFactory(d -> {
            Auction auc = d.getValue();
            boolean expired = auc.getStatus() == Auction.AuctionStatus.RUNNING
                    && auc.getEndTime() != null
                    && java.time.LocalDateTime.now().isAfter(auc.getEndTime());
            String key = expired ? "FINISHED" : auc.getStatus().toString();
            return new SimpleStringProperty(key);
        });
        aucStatusCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setStyle(""); return; }
                switch (val) {
                    case "RUNNING"   -> { setText("● Đang diễn ra");
                        setStyle("-fx-text-fill: #1b7a34; -fx-font-weight: bold;"); }
                    case "OPEN"      -> { setText("● Sắp diễn ra");
                        setStyle("-fx-text-fill: #1565c0; -fx-font-weight: bold;"); }
                    case "FINISHED"  -> { setText("● Đã kết thúc");
                        setStyle("-fx-text-fill: #888888;"); }
                    case "PAID"      -> { setText("● Đã thanh toán");
                        setStyle("-fx-text-fill: #6a1b9a;"); }
                    case "CANCELLED" -> { setText("● Đã hủy");
                        setStyle("-fx-text-fill: #c62828;"); }
                    default          -> { setText("● " + val); setStyle(""); }
                }
            }
        });

        // Dùng bidsCache thay vì gọi server từng cell
        aucWinnerCol.setCellValueFactory(d -> {
            String aId = d.getValue().getId();
            List<BidTransaction> bids = bidsCache.get(aId);
            if (bids != null && !bids.isEmpty()) {
                java.util.Optional<BidTransaction> winner = bids.stream()
                        .filter(b -> b.getStatus() == BidTransaction.BidStatus.WON)
                        .findFirst();
                if (winner.isEmpty()) {
                    winner = bids.stream()
                            .filter(b -> b.getStatus() == BidTransaction.BidStatus.ACTIVE)
                            .reduce((a, b) -> b);
                }
                if (winner.isPresent())
                    return new SimpleStringProperty("🏆 " + resolveUserName(winner.get().getBidderId()));
            }
            // Fallback về currentLeaderId
            String winnerId = d.getValue().getCurrentLeaderId();
            if (winnerId == null || winnerId.isEmpty()) return new SimpleStringProperty("—");
            return new SimpleStringProperty("🏆 " + resolveUserName(winnerId));
        });

        aucActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button cancelBtn = new Button("❌ Hủy");
            private final Button finishBtn = new Button("🏁 Kết thúc");
            private final HBox box = new HBox(4, cancelBtn, finishBtn);
            {
                cancelBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand; -fx-font-size: 10;");
                finishBtn.setStyle("-fx-background-color: #fff3e0; -fx-text-fill: #e65100;" +
                        "-fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand; -fx-font-size: 10;");
                cancelBtn.setOnAction(e -> {
                    Auction a = getTableView().getItems().get(getIndex());
                    if (a.getStatus() == Auction.AuctionStatus.RUNNING
                            || a.getStatus() == Auction.AuctionStatus.OPEN) {
                        confirmCancelAuction(a);
                    } else {
                        showInfo("Chỉ hủy được phiên RUNNING hoặc OPEN!");
                    }
                });

                finishBtn.setOnAction(e -> {
                    Auction a = getTableView().getItems().get(getIndex());
                    if (a.getStatus() != Auction.AuctionStatus.RUNNING) {
                        showInfo("Chỉ kết thúc sớm được phiên đang RUNNING!"); return;
                    }
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Kết thúc sớm");
                    confirm.setHeaderText("Kết thúc phiên #" + a.getId() + " ngay bây giờ?");
                    confirm.setContentText("Người dẫn đầu sẽ thắng với giá hiện tại.");
                    confirm.showAndWait().ifPresent(resp -> {
                        if (resp == ButtonType.OK) {
                            Item aItem = items.stream()
                                    .filter(i -> i.getId().equals(a.getItemId()))
                                    .findFirst().orElse(null);
                            Seller aSeller = users.stream()
                                    .filter(u -> u instanceof Seller && u.getId().equals(a.getSellerId()))
                                    .map(u -> (Seller) u).findFirst().orElse(null);
                            a.finish(aItem, aSeller);
                            ServerClient.getInstance().send("UPDATE_AUCTION", a);
                            ServerClient.getInstance().send("UPDATE_AUCTION_STATUS",
                                    a.getId(), a.getStatus());
                            String winnerId = a.getCurrentLeaderId();
                            if (winnerId != null) {
                                ServerClient.getInstance().send("MARK_ALL_OUTBID", a.getId());
                                ServerClient.getInstance().send("MARK_WON", a.getId(), winnerId);
                            }
                            if (aItem != null) ServerClient.getInstance().send("UPDATE_ITEM", aItem);
                            fetchAllData(); refreshStats(); loadAuctions();
                            showInfo("Phiên #" + a.getId() + " đã kết thúc!\n"
                                    + (winnerId != null
                                    ? "Người thắng: " + resolveUserName(winnerId)
                                    + "\nGiá: " + String.format("%,.0f đ", a.getCurrentHighestBid())
                                    : "Không có người đặt giá."));
                        }
                    });
                });
            }
            @Override protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    private void confirmCancelAuction(Auction auction) {
        String leaderId   = auction.getCurrentLeaderId();
        String leaderName = resolveUserName(leaderId);
        String detail = (leaderId != null)
                ? "\nNgười dẫn đầu (" + leaderName + ") sẽ được hoàn "
                + String.format("%,.0f đ", auction.getCurrentHighestBid()) + "."
                : "\nChưa có ai đặt giá.";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận hủy phiên");
        confirm.setHeaderText("Hủy phiên #" + auction.getId());
        confirm.setContentText("Bạn chắc chắn?" + detail);

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                if (leaderId != null) {
                    users.stream()
                            .filter(u -> u.getId().equals(leaderId) && u instanceof Bidder)
                            .map(u -> (Bidder) u).findFirst().ifPresent(bidder -> {
                                bidder.refund(auction.getCurrentHighestBid());
                                ServerClient.getInstance().send("UPDATE_BALANCE",
                                        bidder.getId(), bidder.getBalance());
                            });
                    auction.getBidHistory().forEach(b -> {
                        if (b.getStatus() == BidTransaction.BidStatus.ACTIVE)
                            b.setStatus(BidTransaction.BidStatus.CANCELLED);
                    });
                }
                auction.setStatus(Auction.AuctionStatus.CANCELLED);
                ServerClient.getInstance().send("UPDATE_AUCTION", auction);
                ServerClient.getInstance().send("UPDATE_AUCTION_STATUS",
                        auction.getId(), Auction.AuctionStatus.CANCELLED);
                if (leaderId != null)
                    ServerClient.getInstance().send("MARK_ALL_OUTBID", auction.getId());
                fetchAllData(); refreshStats(); loadAuctions();
                showInfo("Đã hủy phiên #" + auction.getId()
                        + (leaderId != null ? "\nĐã hoàn tiền cho: " + leaderName : ""));
            }
        });
    }

    private String resolveUserName(String userId) {
        if (userId == null || userId.isEmpty()) return "—";
        return users.stream().filter(u -> u.getId().equals(userId))
                .map(User::getFullName).findFirst().orElse(userId);
    }

    private void loadUsers() {
        // Hoạt động lên trước, bị khóa xuống dưới
        java.util.List<User> sorted = users.stream()
                .sorted(java.util.Comparator.comparingInt(u -> u.isActive() ? 0 : 1))
                .collect(Collectors.toList());
        userTable.getItems().setAll(sorted);
    }

    private void loadAuctions() {
        // RUNNING → OPEN → còn lại
        java.util.List<Auction> sorted = auctions.stream()
                .sorted(java.util.Comparator.comparingInt(a -> switch (a.getStatus()) {
                    case RUNNING -> 0;
                    case OPEN    -> 1;
                    default      -> 2;
                }))
                .collect(Collectors.toList());
        auctionTable.getItems().setAll(sorted);
        auctionTable.refresh();
    }

    private void filterCurrentPane(String keyword) {
        String kw = keyword.toLowerCase().trim();
        if (userPane.isVisible()) {
            userTable.getItems().setAll(users.stream()
                    .filter(u -> kw.isEmpty()
                            || u.getFullName().toLowerCase().contains(kw)
                            || u.getEmail().toLowerCase().contains(kw))
                    .sorted(java.util.Comparator.comparingInt(u -> u.isActive() ? 0 : 1))
                    .collect(Collectors.toList()));
        } else if (auctionPane.isVisible()) {
            auctionTable.getItems().setAll(auctions.stream()
                    .filter(a -> kw.isEmpty() || a.getId().contains(kw))
                    .sorted(java.util.Comparator.comparingInt(a -> switch (a.getStatus()) {
                        case RUNNING -> 0;
                        case OPEN    -> 1;
                        default      -> 2;
                    }))
                    .collect(Collectors.toList()));
        }
    }

    private void refreshStats() {
        statUsers.setText("👥 Người dùng: " + users.size());
        statAuctions.setText("🔨 Phiên đấu giá: " + auctions.size());
    }

    private void show(VBox p) { p.setVisible(true);  p.setManaged(true); }
    private void hide(VBox p) { p.setVisible(false); p.setManaged(false); }
    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setHeaderText(null); a.setContentText(msg); a.showAndWait();
    }
    private void navigate(String fxml, int w, int h) {
        if (refreshTimer != null) refreshTimer.stop();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) pageTitleLabel.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}