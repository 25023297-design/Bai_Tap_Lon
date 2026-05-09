package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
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
    @FXML private TableView<User> userTable;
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
    @FXML private TableView<Item> itemTable;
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

    @FXML
    private void handleLogout() {
        navigate("/auctionsystem/login-view.fxml", 900, 600);
    }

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

                banBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    u.setActive(false);
                    getTableView().refresh();
                    showInfo("Đã khóa tài khoản: " + u.getUsername());
                });
                unbanBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    u.setActive(true);
                    getTableView().refresh();
                    showInfo("Đã mở khóa tài khoản: " + u.getUsername());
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
        aucItemCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemId()));
        aucPriceCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getCurrentHighestBid())));
        aucStatusCol.setCellValueFactory(d -> {
            String status = d.getValue().getStatus().toString();
            String display = switch (status) {
                case "OPEN"      -> "🟡 Sắp diễn ra";
                case "RUNNING"   -> "🟢 Đang diễn ra";
                case "FINISHED"  -> "✅ Đã kết thúc";
                case "CANCELLED" -> "❌ Đã hủy";
                default          -> status;
            };
            return new SimpleStringProperty(display);
        });

        aucWinnerCol.setCellValueFactory(d -> {
            String winner = d.getValue().getCurrentLeaderId();
            if (winner != null && !winner.isEmpty()) {
                return new SimpleStringProperty("🏆 " + winner);
            }
            return new SimpleStringProperty("—");
        });

        aucActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button cancelBtn     = new Button("❌ Hủy phiên");
            private final Button viewWinnerBtn = new Button("🏆 Xem winner");
            private final HBox box = new HBox(6, cancelBtn, viewWinnerBtn);
            {
                cancelBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand; -fx-font-size: 10;");
                viewWinnerBtn.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32;" +
                        "-fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand; -fx-font-size: 10;");

                cancelBtn.setOnAction(e -> {
                    Auction a = getTableView().getItems().get(getIndex());
                    if (a.getStatus() == Auction.AuctionStatus.RUNNING
                            || a.getStatus() == Auction.AuctionStatus.OPEN) {
                        confirmCancelAuction(a);
                    } else {
                        showInfo("Chỉ có thể hủy phiên đang diễn ra hoặc sắp diễn ra!");
                    }
                });

                viewWinnerBtn.setOnAction(e -> {
                    Auction a = getTableView().getItems().get(getIndex());
                    String winner = a.getCurrentLeaderId();
                    if (winner != null && !winner.isEmpty()) {
                        showInfo("🏆 Người dẫn đầu phiên #" + a.getId() + ": " + winner
                                + "\n💰 Giá: " + String.format("%,.0f đ", a.getCurrentHighestBid()));
                    } else if (a.getStatus() == Auction.AuctionStatus.FINISHED
                            || a.getStatus() == Auction.AuctionStatus.CANCELLED) {
                        showInfo("Phiên #" + a.getId() + " không có người đặt giá!");
                    } else {
                        showInfo("Phiên #" + a.getId() + " chưa kết thúc!");
                    }
                });
            }
            @Override protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    private void confirmCancelAuction(Auction auction) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận hủy phiên");
        confirm.setHeaderText("Hủy phiên đấu giá #" + auction.getId());
        confirm.setContentText("Hành động này sẽ hủy phiên đấu giá. Bạn chắc chắn?");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                auction.setStatus(Auction.AuctionStatus.CANCELLED);

                // Thông báo người đang dẫn đầu
                if (auction.getCurrentLeaderId() != null) {
                    for (User user : AuctionManager.getInstance().getUsers()) {
                        if (user.getId().equals(auction.getCurrentLeaderId())
                                && user instanceof Bidder) {
                            showInfo("Phiên đã hủy.\nNgười dẫn đầu: " + user.getFullName()
                                    + "\nGiá: " + String.format("%,.0f đ",
                                    auction.getCurrentHighestBid()));
                            break;
                        }
                    }
                }

                refreshStats();
                loadAuctions();
                showInfo("Đã hủy phiên đấu giá #" + auction.getId());
            }
        });
    }

    private void setupItemTable() {
        itemNameCol2.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        itemSellerCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSellerID()));
        itemPriceCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getStartingPrice())));
        itemStatusCol2.setCellValueFactory(d -> {
            String status = d.getValue().getStatus().toString();
            String display = switch (status) {
                case "ACTIVE"  -> "✅ Hoạt động";
                case "REMOVED" -> "❌ Đã xóa";
                default        -> status;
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
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Xác nhận xóa");
                    confirm.setHeaderText("Xóa sản phẩm: " + item.getName());
                    confirm.setContentText("Bạn có chắc chắn muốn xóa sản phẩm này?");
                    confirm.showAndWait().ifPresent(btn -> {
                        if (btn == ButtonType.OK) {
                            item.setStatus(Item.itemStatus.REMOVED);
                            getTableView().refresh();
                            refreshStats();
                            showInfo("Đã xóa sản phẩm: " + item.getName());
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

    private void loadUsers() {
        userTable.getItems().setAll(AuctionManager.getInstance().getUsers());
    }

    private void loadAuctions() {
        auctionTable.getItems().setAll(AuctionManager.getInstance().getAuctions());
    }

    private void loadItems() {
        itemTable.getItems().setAll(AuctionManager.getInstance().getItems());
    }

    private void filterCurrentPane(String keyword) {
        String kw = keyword.toLowerCase().trim();
        if (userPane.isVisible()) {
            List<User> filtered = AuctionManager.getInstance().getUsers().stream()
                    .filter(u -> kw.isEmpty()
                            || u.getFullName().toLowerCase().contains(kw)
                            || u.getEmail().toLowerCase().contains(kw))
                    .collect(Collectors.toList());
            userTable.getItems().setAll(filtered);
        } else if (auctionPane.isVisible()) {
            List<Auction> filtered = AuctionManager.getInstance().getAuctions().stream()
                    .filter(a -> kw.isEmpty()
                            || a.getId().contains(kw)
                            || a.getItemId().toLowerCase().contains(kw))
                    .collect(Collectors.toList());
            auctionTable.getItems().setAll(filtered);
        } else if (itemPane.isVisible()) {
            List<Item> filtered = AuctionManager.getInstance().getItems().stream()
                    .filter(i -> kw.isEmpty() || i.getName().toLowerCase().contains(kw))
                    .collect(Collectors.toList());
            itemTable.getItems().setAll(filtered);
        }
    }

    private void refreshStats() {
        AuctionManager m = AuctionManager.getInstance();
        statUsers.setText("👥 Người dùng: " + m.getUsers().size());
        statAuctions.setText("🔨 Phiên đấu giá: " + m.getAuctions().size());
        statItems.setText("📦 Sản phẩm: " + m.getItems().size());
    }

    private void show(VBox pane) { pane.setVisible(true);  pane.setManaged(true); }
    private void hide(VBox pane) { pane.setVisible(false); pane.setManaged(false); }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private void navigate(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) pageTitleLabel.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}