package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.*;
import com.auction.model.user.Seller;
import com.auction.pattern.AuctionManager;
import com.auction.pattern.ItemFactory;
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

    @FXML private TextField        itemNameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField        startPriceField;
    @FXML private TextField        hoursField;
    @FXML private TextField        minutesField;
    @FXML private TextField        secondsField;
    @FXML private TextArea         descriptionArea;
    @FXML private Button           submitBtn;

    // FIX: Fields chi tiết theo category (nullable — chỉ tồn tại nếu FXML có)
    @FXML private TextField        brandField;
    @FXML private TextField        warrantyField;
    @FXML private ComboBox<String> conditionCombo;
    @FXML private TextField        artistField;
    @FXML private TextField        yearField;
    @FXML private TextField        mediumField;
    @FXML private CheckBox         certifiedCheck;
    @FXML private ComboBox<String> vehicleTypeCombo;
    @FXML private TextField        mileageField;
    @FXML private VBox             electronicsFields;
    @FXML private VBox             artFields;
    @FXML private VBox             vehicleFields;

    private Seller currentSeller;
    private Item   editingItem = null;

    private static final int APP_WIDTH   = 1100;
    private static final int APP_HEIGHT  = 700;
    private static final int AUTH_WIDTH  = 900;
    private static final int AUTH_HEIGHT = 600;

    @FXML
    public void initialize() {
        categoryCombo.getItems().addAll("Electronics", "Art", "Vehicle");
        categoryCombo.setValue("Electronics");
        categoryCombo.setOnAction(e -> updateCategoryFields(categoryCombo.getValue()));

        if (conditionCombo  != null) {
            conditionCombo.getItems().addAll("NEW", "LIKE_NEW", "USED");
            conditionCombo.setValue("NEW");
        }
        if (vehicleTypeCombo != null) {
            vehicleTypeCombo.getItems().addAll("CAR", "MOTORCYCLE", "TRUCK");
            vehicleTypeCombo.setValue("CAR");
        }
        updateCategoryFields("Electronics");
        setupTable();
    }

    private void updateCategoryFields(String category) {
        if (electronicsFields != null) {
            electronicsFields.setVisible("Electronics".equals(category));
            electronicsFields.setManaged("Electronics".equals(category));
        }
        if (artFields != null) {
            artFields.setVisible("Art".equals(category));
            artFields.setManaged("Art".equals(category));
        }
        if (vehicleFields != null) {
            vehicleFields.setVisible("Vehicle".equals(category));
            vehicleFields.setManaged("Vehicle".equals(category));
        }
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
            Scene scene = new Scene(loader.load(), APP_WIDTH, APP_HEIGHT);
            AuctionListController ctrl = loader.getController();
            ctrl.setSeller(currentSeller);
            ctrl.setRole("SELLER");
            Stage stage = (Stage) itemTable.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML private void handleLogout() { navigateTo("/auctionsystem/login-view.fxml", AUTH_WIDTH, AUTH_HEIGHT); }

    // ── SIDEBAR ─────────────────────────────────────────────────────────

    @FXML
    private void showMyItems() {
        pageTitleLabel.setText("📦 Sản phẩm của tôi");
        showPane(itemListPane); hidePane(addItemPane); hidePane(revenuePane);
        loadMyItems();
    }

    @FXML
    private void showAddForm() {
        formTitleLabel.setText("➕ Đăng sản phẩm mới");
        submitBtn.setText("✅ Đăng sản phẩm");
        editingItem = null;
        clearForm();
        hidePane(itemListPane); showPane(addItemPane); hidePane(revenuePane);
    }

    @FXML
    private void showRevenue() {
        pageTitleLabel.setText("💰 Thống kê doanh thu");
        hidePane(itemListPane); hidePane(addItemPane); showPane(revenuePane);

        int itemCount  = currentSeller != null ? currentSeller.getTotalItemListed() : 0;
        double revenue = currentSeller != null ? currentSeller.getTotalRevenue()    : 0;
        long activeCount = AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> currentSeller != null && a.getSellerId().equals(currentSeller.getId())
                        && a.getStatus() == Auction.AuctionStatus.RUNNING)
                .count();

        revItemCountLabel.setText(String.valueOf(itemCount));
        revTotalLabel.setText(String.format("%,.0f đ", revenue));
        revActiveLabel.setText(String.valueOf(activeCount));

        // FIX: Hiển thị kết quả từng phiên đã FINISHED
        showFinishedAuctionsSummary();
    }

    /** FIX: Màn hình "ai thắng, giá bao nhiêu" cho các phiên đã kết thúc */
    private void showFinishedAuctionsSummary() {
        if (currentSeller == null) return;
        List<Auction> finished = AuctionManager.getInstance().getAuctions().stream()
                .filter(a -> a.getSellerId().equals(currentSeller.getId())
                        && (a.getStatus() == Auction.AuctionStatus.FINISHED
                        || a.getStatus() == Auction.AuctionStatus.PAID))
                .collect(Collectors.toList());
        if (finished.isEmpty()) return;

        StringBuilder sb = new StringBuilder("📋 Kết quả các phiên đã hoàn thành:\n\n");
        for (Auction a : finished) {
            Item item = AuctionManager.getInstance().findItemById(a.getItemId());
            String itemName   = item != null ? item.getName() : "ID: " + a.getItemId();
            String winnerId   = a.getCurrentLeaderId();
            String winnerName = "Không có";
            if (winnerId != null) {
                for (var u : AuctionManager.getInstance().getUsers()) {
                    if (u.getId().equals(winnerId)) { winnerName = u.getFullName(); break; }
                }
            }
            sb.append("🔨 Phiên #").append(a.getId()).append(" — ").append(itemName).append("\n");
            sb.append("   🏆 Người thắng: ").append(winnerName).append("\n");
            sb.append("   💰 Giá: ").append(String.format("%,.0f đ", a.getCurrentHighestBid()))
                    .append("\n\n");
        }
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle("Kết quả phiên đấu giá");
        info.setHeaderText("Phiên đã kết thúc — " + currentSeller.getFullName());
        info.setContentText(sb.toString());
        info.showAndWait();
    }

    @FXML
    private void hideForm() {
        showPane(itemListPane); hidePane(addItemPane); hidePane(revenuePane);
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
            @Override protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty); setGraphic(empty ? null : box);
            }
        });
    }

    private void loadMyItems() {
        itemTable.getItems().clear();
        if (currentSeller == null) return;
        itemTable.getItems().addAll(
                AuctionManager.getInstance().getItems().stream()
                        .filter(i -> i.getSellerID().equals(currentSeller.getId()))
                        .collect(Collectors.toList()));
    }

    // ── SUBMIT ──────────────────────────────────────────────────────────

    @FXML
    private void handleSubmitItem() {
        String name        = itemNameField.getText().trim();
        String category    = categoryCombo.getValue();
        String priceStr    = startPriceField.getText().trim();
        String description = descriptionArea.getText().trim();

        String hStr = hoursField   != null ? hoursField.getText().trim()   : "0";
        String mStr = minutesField != null ? minutesField.getText().trim() : "0";
        String sStr = secondsField != null ? secondsField.getText().trim() : "0";

        if (name.isEmpty() || priceStr.isEmpty()) {
            formErrorLabel.setText("⚠️ Vui lòng nhập tên và giá khởi điểm!"); return;
        }

        double startPrice;
        int totalSeconds;
        try {
            startPrice   = Double.parseDouble(priceStr);
            int h = hStr.isEmpty() ? 0 : Integer.parseInt(hStr);
            int m = mStr.isEmpty() ? 0 : Integer.parseInt(mStr);
            int s = sStr.isEmpty() ? 0 : Integer.parseInt(sStr);
            totalSeconds = h * 3600 + m * 60 + s;
            if (totalSeconds <= 0) totalSeconds = 7200;
        } catch (NumberFormatException e) {
            formErrorLabel.setText("⚠️ Giá hoặc thời gian không hợp lệ!"); return;
        }
        if (startPrice <= 0) {
            formErrorLabel.setText("⚠️ Giá khởi điểm phải lớn hơn 0!"); return;
        }

        AuctionManager manager = AuctionManager.getInstance();

        if (editingItem != null) {
            // FIX: Sửa đầy đủ name + description + price
            editingItem.setName(name);
            editingItem.setDescription(description);
            boolean hasActiveBid = manager.getAuctions().stream()
                    .anyMatch(a -> a.getItemId().equals(editingItem.getId())
                            && a.getStatus() == Auction.AuctionStatus.RUNNING
                            && a.getCurrentLeaderId() != null);
            if (hasActiveBid) {
                formErrorLabel.setText("⚠️ Không thể sửa giá — phiên đã có người đặt!");
                formErrorLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 11;");
                return;
            }
            editingItem.setStartingPrice(startPrice);
            manager.saveData(); // FIX: persist thay đổi
            formErrorLabel.setText("✅ Cập nhật thành công!");
            formErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");
        } else {
            // FIX: Tạo item với thông tin chi tiết từ form
            Item newItem = createItemWithDetails(category, name, description, startPrice);
            newItem.setStatus(Item.itemStatus.ACTIVE);
            manager.addItem(newItem);
            currentSeller.addItem();
            manager.saveData(); // FIX: persist seller.totalItemListed

            Auction auction = new Auction(
                    newItem.getId(), currentSeller.getId(),
                    LocalDateTime.now(),
                    LocalDateTime.now().plusSeconds(totalSeconds),
                    startPrice);
            auction.setStatus(Auction.AuctionStatus.RUNNING);
            manager.addAuction(auction);

            formErrorLabel.setText("✅ Đăng thành công! Phiên đã tạo.\n   "
                    + newItem.getCategoryInfo());
            formErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");
        }

        refreshStats(); loadMyItems(); clearForm();
    }

    /** FIX: Đọc fields chi tiết theo category và tạo item đúng subclass */
    private Item createItemWithDetails(String category, String name, String desc, double price) {
        return switch (category) {
            case "Electronics" -> {
                String brand = val(brandField, "Chưa rõ");
                int warranty = 12;
                try { if (warrantyField != null) warranty = Integer.parseInt(warrantyField.getText().trim()); }
                catch (Exception ignored) {}
                Electronics.Condition cond = Electronics.Condition.NEW;
                try { if (conditionCombo != null && conditionCombo.getValue() != null)
                    cond = Electronics.Condition.valueOf(conditionCombo.getValue()); }
                catch (Exception ignored) {}
                yield ItemFactory.createElectronics(name, desc, price, currentSeller.getId(), brand, warranty, cond);
            }
            case "Art" -> {
                String artist = val(artistField, "Chưa rõ");
                int year = 2024;
                try { if (yearField != null) year = Integer.parseInt(yearField.getText().trim()); }
                catch (Exception ignored) {}
                String medium = val(mediumField, "Chưa rõ");
                boolean cert = certifiedCheck != null && certifiedCheck.isSelected();
                yield ItemFactory.createArt(name, desc, price, currentSeller.getId(), artist, year, medium, cert);
            }
            case "Vehicle" -> {
                Vehicle.VehicleType vtype = Vehicle.VehicleType.CAR;
                try { if (vehicleTypeCombo != null && vehicleTypeCombo.getValue() != null)
                    vtype = Vehicle.VehicleType.valueOf(vehicleTypeCombo.getValue()); }
                catch (Exception ignored) {}
                String vbrand = val(brandField, "Chưa rõ");
                int vyear = 2024;
                try { if (yearField != null) vyear = Integer.parseInt(yearField.getText().trim()); }
                catch (Exception ignored) {}
                int mileage = 0;
                try { if (mileageField != null) mileage = Integer.parseInt(mileageField.getText().trim()); }
                catch (Exception ignored) {}
                yield ItemFactory.createVehicle(name, desc, price, currentSeller.getId(), vtype, vbrand, vyear, mileage);
            }
            default -> ItemFactory.createItem(category, name, desc, price, currentSeller.getId());
        };
    }

    /** Đọc text từ TextField, trả về fallback nếu null/empty */
    private String val(TextField tf, String fallback) {
        if (tf == null) return fallback;
        String t = tf.getText().trim();
        return t.isEmpty() ? fallback : t;
    }

    private void openEditForm(Item item) {
        editingItem = item;
        formTitleLabel.setText("✏️ Sửa sản phẩm");
        submitBtn.setText("💾 Lưu thay đổi");
        itemNameField.setText(item.getName());
        startPriceField.setText(String.valueOf((long) item.getStartingPrice()));
        descriptionArea.setText(item.getDescription());

        // FIX: Điền thêm thông tin chi tiết
        String cat = item.getClass().getSimpleName();
        categoryCombo.setValue(cat);
        updateCategoryFields(cat);
        if (item instanceof Electronics el) {
            if (brandField    != null) brandField.setText(el.getBrand());
            if (warrantyField != null) warrantyField.setText(String.valueOf(el.getWarrantyMonths()));
            if (conditionCombo!= null) conditionCombo.setValue(el.getCondition().name());
        } else if (item instanceof Art art) {
            if (artistField != null) artistField.setText(art.getArtist());
            if (yearField   != null) yearField.setText(String.valueOf(art.getYearCreated()));
            if (mediumField != null) mediumField.setText(art.getMedium());
            if (certifiedCheck != null) certifiedCheck.setSelected(art.isCertified());
        } else if (item instanceof Vehicle v) {
            if (vehicleTypeCombo != null) vehicleTypeCombo.setValue(v.getVehicleType().name());
            if (brandField  != null) brandField.setText(v.getBrand());
            if (yearField   != null) yearField.setText(String.valueOf(v.getYear()));
            if (mileageField!= null) mileageField.setText(String.valueOf(v.getMileage()));
        }

        formErrorLabel.setText("");
        hidePane(itemListPane); showPane(addItemPane); hidePane(revenuePane);
    }

    private void handleDeleteItem(Item item) {
        // FIX: Guard — không xóa khi đang có phiên RUNNING
        boolean hasRunning = AuctionManager.getInstance().getAuctions().stream()
                .anyMatch(a -> a.getItemId().equals(item.getId())
                        && a.getStatus() == Auction.AuctionStatus.RUNNING);
        if (hasRunning) {
            Alert warn = new Alert(Alert.AlertType.WARNING);
            warn.setTitle("Không thể xóa");
            warn.setHeaderText("Sản phẩm đang có phiên RUNNING!");
            warn.setContentText("Chờ phiên kết thúc hoặc nhờ Admin hủy phiên trước.");
            warn.showAndWait(); return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Xóa: " + item.getName());
        confirm.setContentText("Bạn chắc chắn?");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                item.setStatus(Item.itemStatus.REMOVED);
                AuctionManager.getInstance().saveData();
                loadMyItems(); refreshStats();
            }
        });
    }

    // ── HELPERS ─────────────────────────────────────────────────────────

    private void refreshStats() {
        int count  = currentSeller != null ? currentSeller.getTotalItemListed() : 0;
        double rev = currentSeller != null ? currentSeller.getTotalRevenue()    : 0;
        itemCountLabel.setText("📦 Sản phẩm: " + count);
        revenueLabel.setText("💰 Doanh thu: " + String.format("%,.0f đ", rev));
    }

    private void clearForm() {
        itemNameField.clear(); startPriceField.clear(); descriptionArea.clear();
        if (hoursField    != null) hoursField.clear();
        if (minutesField  != null) minutesField.clear();
        if (secondsField  != null) secondsField.clear();
        if (brandField    != null) brandField.clear();
        if (warrantyField != null) warrantyField.clear();
        if (artistField   != null) artistField.clear();
        if (yearField     != null) yearField.clear();
        if (mediumField   != null) mediumField.clear();
        if (mileageField  != null) mileageField.clear();
        if (certifiedCheck!= null) certifiedCheck.setSelected(false);
        categoryCombo.setValue("Electronics");
        updateCategoryFields("Electronics");
        formErrorLabel.setText("");
        formErrorLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 11;");
    }

    private void showPane(VBox p) { p.setVisible(true);  p.setManaged(true); }
    private void hidePane(VBox p) { p.setVisible(false); p.setManaged(false); }

    private void navigateTo(String fxml, int w, int h) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) itemTable.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}