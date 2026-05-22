package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class AdminController {

    @FXML private Label statUsers;
    @FXML private Label statAuctions;
    @FXML private Label statItems;
    @FXML private Label pageTitleLabel;
    @FXML private TextField searchField;
    @FXML private VBox userPane;
    @FXML private VBox auctionPane;
    @FXML private VBox itemPane;
    @FXML private TableView<User>    userTable;
    @FXML private TableColumn<User, String> userNameCol;
    @FXML private TableColumn<User, String> userEmailCol;
    @FXML private TableColumn<User, String> userRoleCol;
    @FXML private TableColumn<User, String> userStatusCol;
    @FXML private TableColumn<User, String> userActionCol;
    @FXML private TableView<Auction> auctionTable;
    @FXML private TableColumn<Auction, String> aucIdCol;
    @FXML private TableColumn<Auction, String> aucItemCol;
    @FXML private TableColumn<Auction, String> aucPriceCol;
    @FXML private TableColumn<Auction, String> aucStatusCol;
    @FXML private TableColumn<Auction, String> aucWinnerCol;
    @FXML private TableColumn<Auction, String> aucActionCol;
    @FXML private TableView<Item>    itemTable;
    @FXML private TableColumn<Item, String> itemNameCol2;
    @FXML private TableColumn<Item, String> itemSellerCol;
    @FXML private TableColumn<Item, String> itemPriceCol;
    @FXML private TableColumn<Item, String> itemStatusCol2;
    @FXML private TableColumn<Item, String> itemActionCol2;

    @FXML
    public void initialize() {
        setupUserTable();
        setupAuctionTable();
        setupItemTable();
        refreshStats();
        loadUsers();
        searchField.textProperty().addListener((obs, o, n) -> filterCurrentPane(n));
    }

    @FXML private void handleLogout() { navigate("/auctionsystem/login-view.fxml", 900, 600); }

    @FXML
    private void showUsers() {
        pageTitleLabel.setText("👥 Quản lý người dùng");
        show(userPane); hide(auctionPane); hide(itemPane);
        loadUsers();
    }

    @FXML
    private void showAuctions() {
        pageTitleLabel.setText("🔨 Quản lý phiên đấu giá");
        show(auctionPane); hide(userPane); hide(itemPane);
        loadAuctions();
    }

    @FXML
    private void showItems() {
        pageTitleLabel.setText("📦 Quản lý sản phẩm");
        show(itemPane); hide(userPane); hide(auctionPane);
        loadItems();
    }

    private void setupUserTable() {
        userNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));
        userEmailCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        userRoleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRole().toString()));
        userStatusCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().isActive() ? "✅ Hoạt động" : "🔒 Bị khóa"));

        userActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button banBtn   = new Button("🔒 Khóa");
            private final Button unbanBtn = new Button("🔓 Mở");
            private final HBox box = new HBox(6, banBtn, unbanBtn);
            {
                banBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");
                unbanBtn.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");

                // FIX: gọi setActive + saveData để persist, không cần adminObject riêng
                banBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    u.setActive(false);
                    AuctionManager.getInstance().updateUserStatus(u);
                    getTableView().refresh();
                    showInfo("Đã khóa tài khoản: " + u.getFullName()
                            + "\n(AutoBid của user sẽ bị từ chối tự động bởi isActive check)");
                });
                unbanBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    u.setActive(true);
                    AuctionManager.getInstance().updateUserStatus(u);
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

        // FIX: Hiển thị tên item thay vì raw itemId
        aucItemCol.setCellValueFactory(d -> {
            String itemId = d.getValue().getItemId();
            Item item = AuctionManager.getInstance().findItemById(itemId);
            return new SimpleStringProperty(item != null ? item.getName() : "ID: " + itemId);
        });

        aucPriceCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getCurrentHighestBid())));

        aucStatusCol.setCellValueFactory(d -> {
            String display = switch (d.getValue().getStatus().toString()) {
                case "OPEN"      -> "🟡 Sắp diễn ra";
                case "RUNNING"   -> "🟢 Đang diễn ra";
                case "FINISHED"  -> "✅ Đã kết thúc";
                case "CANCELLED" -> "❌ Đã hủy";
                default          -> d.getValue().getStatus().toString();
            };
            return new SimpleStringProperty(display);
        });

        // FIX: Resolve winner ID → tên đầy đủ
        aucWinnerCol.setCellValueFactory(d -> {
            String winnerId = d.getValue().getCurrentLeaderId();
            if (winnerId == null || winnerId.isEmpty()) return new SimpleStringProperty("—");
            return new SimpleStringProperty("🏆 " + resolveUserName(winnerId));
        });

        aucActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button cancelBtn = new Button("❌ Hủy");
            private final Button finishBtn = new Button("🏁 Kết thúc");
            private final Button infoBtn   = new Button("🏆 Chi tiết");
            private final HBox box = new HBox(4, cancelBtn, finishBtn, infoBtn);
            {
                cancelBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand; -fx-font-size: 10;");
                finishBtn.setStyle("-fx-background-color: #fff3e0; -fx-text-fill: #e65100;" +
                        "-fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand; -fx-font-size: 10;");
                infoBtn.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32;" +
                        "-fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand; -fx-font-size: 10;");

                // FIX: Hủy → hoàn tiền bidder dẫn đầu
                cancelBtn.setOnAction(e -> {
                    Auction a = getTableView().getItems().get(getIndex());
                    if (a.getStatus() == Auction.AuctionStatus.RUNNING
                            || a.getStatus() == Auction.AuctionStatus.OPEN) {
                        confirmCancelAuction(a);
                    } else {
                        showInfo("Chỉ hủy được phiên RUNNING hoặc OPEN!");
                    }
                });

                // FIX: Kết thúc sớm → gọi auction.finish() đúng cách
                finishBtn.setOnAction(e -> {
                    Auction a = getTableView().getItems().get(getIndex());
                    if (a.getStatus() != Auction.AuctionStatus.RUNNING) {
                        showInfo("Chỉ kết thúc sớm được phiên đang RUNNING!");
                        return;
                    }
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Kết thúc sớm");
                    confirm.setHeaderText("Kết thúc phiên #" + a.getId() + " ngay bây giờ?");
                    confirm.setContentText("Người dẫn đầu sẽ thắng với giá hiện tại.");
                    confirm.showAndWait().ifPresent(resp -> {
                        if (resp == ButtonType.OK) {
                            Item aItem = AuctionManager.getInstance().findItemById(a.getItemId());
                            Seller aSeller = null;
                            for (User u : AuctionManager.getInstance().getUsers()) {
                                if (u instanceof Seller && u.getId().equals(a.getSellerId())) {
                                    aSeller = (Seller) u; break;
                                }
                            }
                            a.finish(aItem, aSeller);
                            refreshStats(); loadAuctions();
                            String winnerId = a.getCurrentLeaderId();
                            showInfo("Phiên #" + a.getId() + " đã kết thúc!\n"
                                    + (winnerId != null
                                    ? "Người thắng: " + resolveUserName(winnerId)
                                    + "\nGiá: " + String.format("%,.0f đ", a.getCurrentHighestBid())
                                    : "Không có người đặt giá."));
                        }
                    });
                });

                infoBtn.setOnAction(e -> {
                    Auction a = getTableView().getItems().get(getIndex());
                    String winnerId = a.getCurrentLeaderId();
                    if (winnerId != null && !winnerId.isEmpty()) {
                        showInfo("🏆 " + resolveUserName(winnerId)
                                + "\n💰 " + String.format("%,.0f đ", a.getCurrentHighestBid()));
                    } else {
                        showInfo("Phiên #" + a.getId() + " chưa có người đặt giá.");
                    }
                });
            }
            @Override protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    /** FIX: Hủy phiên → hoàn tiền bidder dẫn đầu TRƯỚC khi set CANCELLED */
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
                // Hoàn tiền cho bidder dẫn đầu
                if (leaderId != null) {
                    for (User user : AuctionManager.getInstance().getUsers()) {
                        if (user.getId().equals(leaderId) && user instanceof Bidder bidder) {
                            bidder.refund(auction.getCurrentHighestBid());
                            break;
                        }
                    }
                    // Đánh dấu tất cả BidTransaction ACTIVE → CANCELLED
                    auction.getBidHistory().forEach(b -> {
                        if (b.getStatus() == com.auction.model.BidTransaction.BidStatus.ACTIVE)
                            b.setStatus(com.auction.model.BidTransaction.BidStatus.CANCELLED);
                    });
                }
                auction.setStatus(Auction.AuctionStatus.CANCELLED);
                AuctionManager.getInstance().saveAuction(auction);
                refreshStats(); loadAuctions();
                showInfo("Đã hủy phiên #" + auction.getId()
                        + (leaderId != null ? "\nĐã hoàn tiền cho: " + leaderName : ""));
            }
        });
    }

    private void setupItemTable() {
        itemNameCol2.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        // FIX: Resolve seller ID → tên
        itemSellerCol.setCellValueFactory(d ->
                new SimpleStringProperty(resolveUserName(d.getValue().getSellerID())));
        itemPriceCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getStartingPrice())));
        itemStatusCol2.setCellValueFactory(d -> {
            String display = switch (d.getValue().getStatus().toString()) {
                case "ACTIVE"  -> "✅ Hoạt động";
                case "SOLD"    -> "💰 Đã bán";
                case "REMOVED" -> "❌ Đã xóa";
                case "PENDING" -> "🟡 Chờ duyệt";
                default        -> d.getValue().getStatus().toString();
            };
            return new SimpleStringProperty(display);
        });

        itemActionCol2.setCellFactory(col -> new TableCell<>() {
            private final Button removeBtn = new Button("🗑️ Xóa");
            {
                removeBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");
                removeBtn.setOnAction(e -> {
                    Item item = getTableView().getItems().get(getIndex());
                    // FIX: Guard — không xóa item đang có phiên RUNNING
                    boolean hasRunning = AuctionManager.getInstance().getAuctions().stream()
                            .anyMatch(a -> a.getItemId().equals(item.getId())
                                    && a.getStatus() == Auction.AuctionStatus.RUNNING);
                    if (hasRunning) {
                        showInfo("❌ Không thể xóa! Sản phẩm đang có phiên RUNNING.\nHãy hủy phiên trước.");
                        return;
                    }
                    Alert dlg = new Alert(Alert.AlertType.CONFIRMATION);
                    dlg.setTitle("Xác nhận xóa");
                    dlg.setHeaderText("Xóa: " + item.getName());
                    dlg.setContentText("Bạn chắc chắn?");
                    dlg.showAndWait().ifPresent(btn -> {
                        if (btn == ButtonType.OK) {
                            item.setStatus(Item.itemStatus.REMOVED);
                            AuctionManager.getInstance().saveItem(item);
                            getTableView().refresh();
                            refreshStats();
                        }
                    });
                });
            }
            @Override protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty ? null : removeBtn);
            }
        });
    }

    /** Helper: resolve user ID → full name */
    private String resolveUserName(String userId) {
        if (userId == null || userId.isEmpty()) return "—";
        for (User u : AuctionManager.getInstance().getUsers()) {
            if (u.getId().equals(userId)) return u.getFullName();
        }
        return userId;
    }

    private void loadUsers()    { userTable.getItems().setAll(AuctionManager.getInstance().getUsers()); }
    private void loadAuctions() { auctionTable.getItems().setAll(AuctionManager.getInstance().getAuctions()); }
    private void loadItems()    { itemTable.getItems().setAll(AuctionManager.getInstance().getItems()); }

    private void filterCurrentPane(String keyword) {
        String kw = keyword.toLowerCase().trim();
        if (userPane.isVisible()) {
            userTable.getItems().setAll(AuctionManager.getInstance().getUsers().stream()
                    .filter(u -> kw.isEmpty()
                            || u.getFullName().toLowerCase().contains(kw)
                            || u.getEmail().toLowerCase().contains(kw))
                    .collect(Collectors.toList()));
        } else if (auctionPane.isVisible()) {
            auctionTable.getItems().setAll(AuctionManager.getInstance().getAuctions().stream()
                    .filter(a -> kw.isEmpty()
                            || a.getId().contains(kw)
                            || a.getItemId().toLowerCase().contains(kw))
                    .collect(Collectors.toList()));
        } else if (itemPane.isVisible()) {
            itemTable.getItems().setAll(AuctionManager.getInstance().getItems().stream()
                    .filter(i -> kw.isEmpty() || i.getName().toLowerCase().contains(kw))
                    .collect(Collectors.toList()));
        }
    }

    private void refreshStats() {
        AuctionManager m = AuctionManager.getInstance();
        statUsers.setText("👥 Người dùng: " + m.getUsers().size());
        statAuctions.setText("🔨 Phiên đấu giá: " + m.getAuctions().size());
        statItems.setText("📦 Sản phẩm: " + m.getItems().size());
    }

    private void show(VBox p) { p.setVisible(true);  p.setManaged(true); }
    private void hide(VBox p) { p.setVisible(false); p.setManaged(false); }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setHeaderText(null); a.setContentText(msg); a.showAndWait();
    }

    private void navigate(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) pageTitleLabel.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}