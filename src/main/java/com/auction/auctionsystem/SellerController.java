package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.Art;
import com.auction.model.item.Electronics;
import com.auction.model.item.Item;
import com.auction.model.item.Vehicle;
import com.auction.model.user.Seller;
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

    @FXML private VBox itemListPane;
    @FXML private VBox addItemPane;

    @FXML private TableView<Item> itemTable;
    @FXML private TableColumn<Item, String> itemNameCol;
    @FXML private TableColumn<Item, String> itemCategoryCol;
    @FXML private TableColumn<Item, String> itemStartPriceCol;
    @FXML private TableColumn<Item, String> itemStatusCol;
    @FXML private TableColumn<Item, String> itemActionCol;

    @FXML private TextField itemNameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField startPriceField;
    @FXML private TextField endTimeField;
    @FXML private TextArea descriptionArea;
    @FXML private Button submitBtn;

    // Seller hiện đang đăng nhập — được set từ LoginController
    private Seller currentSeller;
    // Item đang chỉnh sửa (null = thêm mới)
    private Item editingItem = null;

    @FXML
    public void initialize() {
        categoryCombo.getItems().addAll("Electronics", "Art", "Vehicle");
        categoryCombo.setValue("Electronics");
        setupTable();
    }

    /** LoginController gọi method này sau khi load FXML */
    public void setSeller(Seller seller) {
        this.currentSeller = seller;
        sellerNameLabel.setText("👤 " + seller.getFullName());
        refreshStats();
        loadMyItems();
    }

    // ── NAVIGATION ──────────────────────────────────────────────────────

    @FXML
    private void goToAuctionList() {
        navigateTo("/auctionsystem/auction-list-view.fxml", 1100, 700);
    }

    @FXML
    private void handleLogout() {
        navigateTo("/auctionsystem/login-view.fxml", 900, 600);
    }

    // ── SIDEBAR MENU ────────────────────────────────────────────────────

    @FXML
    private void showMyItems() {
        pageTitleLabel.setText("📦 Sản phẩm của tôi");
        showPane(itemListPane);
        hidePane(addItemPane);
        loadMyItems();
    }

    @FXML
    private void showAddForm() {
        formTitleLabel.setText("➕ Đăng sản phẩm mới");
        submitBtn.setText("✅ Đăng sản phẩm");
        editingItem = null;
        clearForm();
        showPane(addItemPane);
        hidePane(itemListPane);
    }

    @FXML
    private void showRevenue() {
        double rev = currentSeller != null ? currentSeller.getTotalRevenue() : 0;
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Doanh thu");
        alert.setHeaderText("Thống kê doanh thu");
        alert.setContentText(
                "Tổng sản phẩm đã đăng: " + (currentSeller != null ? currentSeller.getTotalItemListed() : 0)
                + "\nTổng doanh thu: " + String.format("%,.0f đ", rev)
        );
        alert.showAndWait();
    }

    @FXML
    private void hideForm() {
        showPane(itemListPane);
        hidePane(addItemPane);
    }

    // ── TABLE SETUP ─────────────────────────────────────────────────────

    private void setupTable() {
        itemNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        itemCategoryCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getClass().getSimpleName()));
        itemStartPriceCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getStartingPrice())));
        itemStatusCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getStatus().toString()));

        // Cột thao tác: nút Sửa + Xóa
        itemActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("✏️ Sửa");
            private final Button delBtn  = new Button("🗑️ Xóa");
            private final HBox box = new HBox(6, editBtn, delBtn);

            {
                editBtn.setStyle("-fx-background-color: #e3f2fd; -fx-text-fill: #1565c0;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");
                delBtn.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;" +
                        "-fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand; -fx-font-size: 11;");

                editBtn.setOnAction(e -> {
                    Item item = getTableView().getItems().get(getIndex());
                    openEditForm(item);
                });
                delBtn.setOnAction(e -> {
                    Item item = getTableView().getItems().get(getIndex());
                    handleDeleteItem(item);
                });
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

    // ── THÊM / SỬA SẢN PHẨM ────────────────────────────────────────────

    @FXML
    private void handleSubmitItem() {
        String name        = itemNameField.getText().trim();
        String category    = categoryCombo.getValue();
        String priceStr    = startPriceField.getText().trim();
        String hoursStr    = endTimeField.getText().trim();
        String description = descriptionArea.getText().trim();

        if (name.isEmpty() || priceStr.isEmpty()) {
            formErrorLabel.setText("⚠️ Vui lòng nhập tên và giá khởi điểm!");
            return;
        }

        double startPrice;
        int hours;
        try {
            startPrice = Double.parseDouble(priceStr);
            hours = hoursStr.isEmpty() ? 2 : Integer.parseInt(hoursStr);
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
            // Sửa sản phẩm
            editingItem.setName(name);
            formErrorLabel.setText("✅ Cập nhật thành công!");
            formErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");
        } else {
            // Thêm mới
            Item newItem;
            switch (category) {
                case "Art":
                    newItem = new Art(name, description, startPrice, currentSeller.getId(),
                            "Chưa rõ", 2024, "Chưa rõ", false);
                    break;
                case "Vehicle":
                    newItem = new Vehicle(name, description, startPrice, currentSeller.getId(),
                            Vehicle.VehicleType.CAR, "Chưa rõ", 2024, 0);
                    break;
                default:
                    newItem = new Electronics(name, description, startPrice, currentSeller.getId(),
                            "Chưa rõ", 12, Electronics.Condition.NEW);
            }
            newItem.setStatus(Item.itemStatus.ACTIVE);
            manager.addItem(newItem);
            currentSeller.addItem();

            // Tự động tạo phiên đấu giá
            Auction auction = new Auction(
                    newItem.getId(), currentSeller.getId(),
                    LocalDateTime.now(),
                    LocalDateTime.now().plusHours(hours),
                    startPrice
            );
            auction.setStatus(Auction.AuctionStatus.RUNNING);
            manager.addAuction(auction);

            formErrorLabel.setText("✅ Đăng sản phẩm thành công! Phiên đấu giá đã được tạo.");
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
        formErrorLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 11;");
        showPane(addItemPane);
        hidePane(itemListPane);
    }

    private void handleDeleteItem(Item item) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Xóa sản phẩm: " + item.getName());
        confirm.setContentText("Bạn có chắc chắn muốn xóa sản phẩm này?");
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
        int count = currentSeller != null ? currentSeller.getTotalItemListed() : 0;
        double rev = currentSeller != null ? currentSeller.getTotalRevenue() : 0;
        itemCountLabel.setText("📦 Sản phẩm: " + count);
        revenueLabel.setText("💰 Doanh thu: " + String.format("%,.0f đ", rev));
    }

    private void clearForm() {
        itemNameField.clear();
        startPriceField.clear();
        endTimeField.clear();
        descriptionArea.clear();
        categoryCombo.setValue("Electronics");
        formErrorLabel.setText("");
        formErrorLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 11;");
    }

    private void showPane(VBox pane) {
        pane.setVisible(true);
        pane.setManaged(true);
    }

    private void hidePane(VBox pane) {
        pane.setVisible(false);
        pane.setManaged(false);
    }

    private void navigateTo(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) sellerNameLabel.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
