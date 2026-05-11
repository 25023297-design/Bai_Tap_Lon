package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Seller;
import com.auction.pattern.AuctionManager;
import com.auction.pattern.ItemFactory;
import com.auction.auctionsystem.AuctionListController;
import com.auction.auctionsystem.LoginController;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class SellerController {

    @FXML private Label sellerNameLabel;
    @FXML private Label revenueLabel;
    @FXML private Label itemCountLabel;
    @FXML private Label pageTitleLabel;
    @FXML private Label formTitleLabel;
    @FXML private Label formErrorLabel;

    // Labels trong panel doanh thu
    @FXML private Label revItemCountLabel;
    @FXML private Label revTotalLabel;
    @FXML private Label revActiveLabel;

    @FXML private VBox itemListPane;
    @FXML private VBox addItemPane;
    @FXML private VBox revenuePane;

    @FXML private TableView<Item> itemTable;
    @FXML private TableColumn<Item, String> itemNameCol;
    @FXML private TableColumn<Item, String> itemCategoryCol;
    @FXML private TableColumn<Item, String> itemStartPriceCol;
    @FXML private TableColumn<Item, String> itemStatusCol;
    @FXML private TableColumn<Item, String> itemActionCol;

    @FXML private TextField itemNameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField startPriceField;
    @FXML private TextField hoursField;
    @FXML private TextField minutesField;
    @FXML private TextField secondsField;
    @FXML private TextArea descriptionArea;
    @FXML private Button submitBtn;

    private Seller currentSeller;
    private Item editingItem = null;

    @FXML
    public void initialize() {
        categoryCombo.getItems().addAll("Electronics", "Art", "Vehicle");
        categoryCombo.setValue("Electronics");
        setupTable();
    }

    public void setSeller(Seller seller) {
        this.currentSeller = seller;
        sellerNameLabel.setText("👤 " + seller.getFullName());
        refreshStats();
        loadMyItems();
    }

    // ── NAVIGATION ──────────────────────────────────────────────────────

    @FXML
    private void goToAuctionList() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/auctionsystem/auction-list-view.fxml"));
            Scene scene = new Scene(loader.load(), LoginController.APP_WIDTH, LoginController.APP_HEIGHT);
            AuctionListController ctrl = loader.getController();
            ctrl.setSeller(currentSeller);
            ctrl.setRole("SELLER"); // Seller chỉ xem, không đặt giá
            Stage stage = (Stage) itemTable.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleLogout() {
        navigateTo("/auctionsystem/login-view.fxml", LoginController.AUTH_WIDTH, LoginController.AUTH_HEIGHT);
    }

    // ── SIDEBAR ─────────────────────────────────────────────────────────

    @FXML
    private void showMyItems() {
        pageTitleLabel.setText("📦 Sản phẩm của tôi");
        showPane(itemListPane);
        hidePane(addItemPane);
        hidePane(revenuePane);
        loadMyItems();
    }

    @FXML
    private void showAddForm() {
        formTitleLabel.setText("➕ Đăng sản phẩm mới");
        submitBtn.setText("✅ Đăng sản phẩm");
        editingItem = null;
        clearForm();
        hidePane(itemListPane);
        showPane(addItemPane);
        hidePane(revenuePane);
    }

    @FXML
    private void showRevenue() {
        pageTitleLabel.setText("💰 Thống kê doanh thu");
        hidePane(itemListPane);
        hidePane(addItemPane);
        showPane(revenuePane);

        int itemCount  = currentSeller != null ? currentSeller.getTotalItemListed() : 0;
        double revenue = currentSeller != null ? currentSeller.getTotalRevenue() : 0;

        long activeCount = AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> currentSeller != null
                        && a.getSellerId().equals(currentSeller.getId()))
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING)
                .count();

        revItemCountLabel.setText(String.valueOf(itemCount));
        revTotalLabel.setText(String.format("%,.0f đ", revenue));
        revActiveLabel.setText(String.valueOf(activeCount));
    }

    @FXML
    private void hideForm() {
        showPane(itemListPane);
        hidePane(addItemPane);
        hidePane(revenuePane);
    }

    // ── TABLE ───────────────────────────────────────────────────────────

    private void setupTable() {
        itemNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        itemCategoryCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getClass().getSimpleName()));
        itemStartPriceCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getStartingPrice())));
        itemStatusCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getStatus().toString()));

        itemActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("✏️ Sửa");
            private final Button delBtn  = new Button("🗑️ Xóa");
            private final HBox box = new HBox(6, editBtn, delBtn);
            {
                editBtn.setStyle("-fx-background-color: #e3f2fd; -fx-text-fill: #1565c0;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");
                delBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");
                editBtn.setOnAction(e -> openEditForm(getTableView().getItems().get(getIndex())));
                delBtn.setOnAction(e  -> handleDeleteItem(getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    private void loadMyItems() {
        itemTable.getItems().clear();
        if (currentSeller == null) return;
        List<Item> myItems = AuctionManager.getInstance().getItems().stream()
                .filter(i -> i.getSellerID().equals(currentSeller.getId()))
                .collect(Collectors.toList());
        itemTable.getItems().addAll(myItems);
    }

    // ── SUBMIT ──────────────────────────────────────────────────────────

    @FXML
    private void handleSubmitItem() {
        String name        = itemNameField.getText().trim();
        String category    = categoryCombo.getValue();
        String priceStr    = startPriceField.getText().trim();
        String description = descriptionArea.getText().trim();

        // Đọc giờ / phút / giây riêng lẻ
        String hStr = hoursField   != null ? hoursField.getText().trim()   : "0";
        String mStr = minutesField != null ? minutesField.getText().trim() : "0";
        String sStr = secondsField != null ? secondsField.getText().trim() : "0";

        if (name.isEmpty() || priceStr.isEmpty()) {
            formErrorLabel.setText("⚠️ Vui lòng nhập tên và giá khởi điểm!");
            return;
        }

        double startPrice;
        int totalSeconds;
        try {
            startPrice = Double.parseDouble(priceStr);
            int h = hStr.isEmpty() ? 0 : Integer.parseInt(hStr);
            int m = mStr.isEmpty() ? 0 : Integer.parseInt(mStr);
            int s = sStr.isEmpty() ? 0 : Integer.parseInt(sStr);
            totalSeconds = h * 3600 + m * 60 + s;
            if (totalSeconds <= 0) totalSeconds = 7200; // mặc định 2 giờ
        } catch (NumberFormatException e) {
            formErrorLabel.setText("⚠️ Giá hoặc thời gian không hợp lệ!");
            return;
        }

        if (startPrice <= 0) {
            formErrorLabel.setText("⚠️ Giá khởi điểm phải lớn hơn 0!");
            return;
        }

        AuctionManager manager = AuctionManager.getInstance();

        if (editingItem != null) {
            editingItem.setName(name);
            formErrorLabel.setText("✅ Cập nhật thành công!");
            formErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");
        } else {
            Item newItem = ItemFactory.createItem(category, name, description,
                    startPrice, currentSeller.getId());
            newItem.setStatus(Item.itemStatus.ACTIVE);
            manager.addItem(newItem);
            currentSeller.addItem();

            Auction auction = new Auction(
                    newItem.getId(), currentSeller.getId(),
                    LocalDateTime.now(),
                    LocalDateTime.now().plusSeconds(totalSeconds),
                    startPrice
            );
            auction.setStatus(Auction.AuctionStatus.RUNNING);
            manager.addAuction(auction);

            formErrorLabel.setText("✅ Đăng thành công! Phiên đấu giá đã được tạo.");
            formErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");
        }

        refreshStats();
        clearForm();
    }

    private void openEditForm(Item item) {
        editingItem = item;
        formTitleLabel.setText("✏️ Sửa sản phẩm");
        submitBtn.setText("💾 Lưu thay đổi");
        itemNameField.setText(item.getName());
        startPriceField.setText(String.valueOf(item.getStartingPrice()));
        descriptionArea.setText(item.getDescription());
        formErrorLabel.setText("");
        hidePane(itemListPane);
        showPane(addItemPane);
        hidePane(revenuePane);
    }

    private void handleDeleteItem(Item item) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Xóa sản phẩm: " + item.getName());
        confirm.setContentText("Bạn có chắc chắn muốn xóa?");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                item.setStatus(Item.itemStatus.REMOVED);
                loadMyItems();
                refreshStats();
            }
        });
    }

    // ── HELPERS ─────────────────────────────────────────────────────────

    private void refreshStats() {
        int count  = currentSeller != null ? currentSeller.getTotalItemListed() : 0;
        double rev = currentSeller != null ? currentSeller.getTotalRevenue() : 0;
        itemCountLabel.setText("📦 Sản phẩm: " + count);
        revenueLabel.setText("💰 Doanh thu: " + String.format("%,.0f đ", rev));
    }

    private void clearForm() {
        itemNameField.clear(); startPriceField.clear(); descriptionArea.clear();
        if (hoursField   != null) hoursField.clear();
        if (minutesField != null) minutesField.clear();
        if (secondsField != null) secondsField.clear();
        categoryCombo.setValue("Electronics");
        formErrorLabel.setText("");
        formErrorLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 11;");
    }

    private void showPane(VBox pane) { pane.setVisible(true);  pane.setManaged(true); }
    private void hidePane(VBox pane) { pane.setVisible(false); pane.setManaged(false); }

    private void navigateTo(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) itemTable.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}