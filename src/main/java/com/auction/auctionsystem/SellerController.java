package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.*;
import com.auction.model.user.Seller;
import com.auction.client.ServerClient;
import com.auction.server.Response;
import java.util.List;
import com.auction.pattern.ItemFactory;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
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

    // Fields chi tiết theo category
    @FXML private TextField        brandField;
    @FXML private TextField        warrantyField;
    @FXML private ComboBox<String> conditionCombo;
    @FXML private TextField        artistField;
    @FXML private TextField        yearField;
    @FXML private TextField        mediumField;
    @FXML private CheckBox         certifiedCheck;
    @FXML private ComboBox<String> vehicleTypeCombo;
    @FXML private TextField        vBrandField;   // tên riêng để tránh trùng
    @FXML private TextField        vYearField;    // tên riêng
    @FXML private TextField        mileageField;
    @FXML private VBox             electronicsFields;
    @FXML private VBox             artFields;
    @FXML private VBox             vehicleFields;

    // FIX: Upload ảnh
    @FXML private ImageView productImageView;
    @FXML private Label     imagePlaceholder;
    @FXML private Label     imagePathLabel;
    private String selectedImagePath = null;

    private Seller currentSeller;

    private static final int APP_WIDTH   = 1100;
    private static final int APP_HEIGHT  = 700;
    private static final int AUTH_WIDTH  = 900;
    private static final int AUTH_HEIGHT = 600;

    @FXML
    public void initialize() {
        categoryCombo.getItems().addAll("Electronics", "Art", "Vehicle");
        categoryCombo.setValue("Electronics");
        categoryCombo.setOnAction(e -> updateCategoryFields(categoryCombo.getValue()));

        if (conditionCombo   != null) { conditionCombo.getItems().addAll("NEW","LIKE_NEW","USED"); conditionCombo.setValue("NEW"); }
        if (vehicleTypeCombo != null) { vehicleTypeCombo.getItems().addAll("CAR","MOTORCYCLE","TRUCK"); vehicleTypeCombo.setValue("CAR"); }

        updateCategoryFields("Electronics");
        setupTable();
    }

    private void updateCategoryFields(String category) {
        if (electronicsFields != null) { electronicsFields.setVisible("Electronics".equals(category)); electronicsFields.setManaged("Electronics".equals(category)); }
        if (artFields         != null) { artFields.setVisible("Art".equals(category));         artFields.setManaged("Art".equals(category)); }
        if (vehicleFields     != null) { vehicleFields.setVisible("Vehicle".equals(category)); vehicleFields.setManaged("Vehicle".equals(category)); }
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
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/auction-list-view.fxml"));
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

    @FXML private void showMyItems() {
        pageTitleLabel.setText("📦 Sản phẩm của tôi");
        showPane(itemListPane); hidePane(addItemPane); hidePane(revenuePane);
        loadMyItems();
    }

    @FXML private void showAddForm() {
        formTitleLabel.setText("➕ Đăng sản phẩm mới");
        submitBtn.setText("✅ Đăng sản phẩm");
        clearForm();
        hidePane(itemListPane); showPane(addItemPane); hidePane(revenuePane);
    }

    @FXML private void showRevenue() {
        pageTitleLabel.setText("💰 Thống kê doanh thu");
        hidePane(itemListPane); hidePane(addItemPane); showPane(revenuePane);

        int itemCount  = currentSeller != null ? currentSeller.getTotalItemListed() : 0;
        double revenue = currentSeller != null ? currentSeller.getTotalRevenue()    : 0;
        Response aResp = ServerClient.getInstance().send("GET_AUCTIONS_BY_SELLER", currentSeller.getId());
        List<Auction> myAuctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : List.of();
        long activeCount = myAuctions.stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.RUNNING).count();

        revItemCountLabel.setText(String.valueOf(itemCount));
        revTotalLabel.setText(String.format("%,.0f đ", revenue));
        revActiveLabel.setText(String.valueOf(activeCount));
        showFinishedAuctionsSummary();
    }

    @SuppressWarnings("unchecked")
    private void showFinishedAuctionsSummary() {
        if (currentSeller == null) return;
        Response aResp2 = ServerClient.getInstance().send("GET_AUCTIONS_BY_SELLER", currentSeller.getId());
        List<Auction> allMine = aResp2.isSuccess() ? (List<Auction>) aResp2.getData() : List.of();
        List<Auction> finished = allMine.stream()
                .filter(a -> a.getStatus() == Auction.AuctionStatus.FINISHED
                        || a.getStatus() == Auction.AuctionStatus.PAID)
                .collect(Collectors.toList());
        if (finished.isEmpty()) return;

        StringBuilder sb = new StringBuilder("📋 Kết quả các phiên đã hoàn thành:\n\n");
        for (Auction a : finished) {
            Response iResp2 = ServerClient.getInstance().send("GET_ALL_ITEMS");
            @SuppressWarnings("unchecked") List<Item> allItems = iResp2.isSuccess() ? (List<Item>) iResp2.getData() : List.of();
            Item item = allItems.stream().filter(i -> i.getId().equals(a.getItemId())).findFirst().orElse(null);
            String itemName   = item != null ? item.getName() : "ID: " + a.getItemId();
            String winnerId   = a.getCurrentLeaderId();
            String winnerName = "Không có";
            if (winnerId != null) {
                Response uResp2 = ServerClient.getInstance().send("GET_ALL_USERS");
                @SuppressWarnings("unchecked") List<com.auction.model.user.User> allUsers = uResp2.isSuccess() ? (List<com.auction.model.user.User>) uResp2.getData() : List.of();
                winnerName = allUsers.stream().filter(u -> u.getId().equals(winnerId)).map(com.auction.model.user.User::getFullName).findFirst().orElse(winnerId);
            }
            sb.append("🔨 Phiên #").append(a.getId()).append(" — ").append(itemName).append("\n");
            sb.append("   🏆 Người thắng: ").append(winnerName).append("\n");
            sb.append("   💰 Giá: ").append(String.format("%,.0f đ", a.getCurrentHighestBid())).append("\n\n");
        }
        showStyledInfo("Kết quả phiên đấu giá",
                "Phiên đã kết thúc — " + currentSeller.getFullName(), sb.toString());
    }

    @FXML private void hideForm() {
        showPane(itemListPane); hidePane(addItemPane); hidePane(revenuePane);
    }

    // ── TABLE — FIX: Seller CHỈ XEM, không có nút sửa/xóa ──────────────

    private void setupTable() {
        itemNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        itemCategoryCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getClass().getSimpleName()));
        itemStartPriceCol.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getStartingPrice())));
        itemStatusCol.setCellValueFactory(d -> new SimpleStringProperty(switch (d.getValue().getStatus().toString()) {
            case "ACTIVE"  -> "✅ Hoạt động";
            case "SOLD"    -> "💰 Đã bán";
            case "REMOVED" -> "❌ Đã xóa";
            default        -> d.getValue().getStatus().toString();
        }));

        // FIX: Cột cuối chỉ hiển thị trạng thái phiên — không có nút sửa/xóa
        // Chỉ Admin mới được sửa/xóa item/phiên
        itemActionCol.setCellValueFactory(d -> {
            // Tìm phiên liên quan đến item này
            String itemId = d.getValue().getId();
            Response aRespCol = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
            @SuppressWarnings("unchecked") List<Auction> allAuctions = aRespCol.isSuccess() ? (List<Auction>) aRespCol.getData() : List.of();
            String auctionStatus = allAuctions.stream()
                    .filter(a -> a.getItemId().equals(itemId))
                    .map(a -> switch (a.getStatus()) {
                        case RUNNING   -> "🟢 Đang đấu giá";
                        case FINISHED  -> "✅ Đã kết thúc";
                        case CANCELLED -> "❌ Đã hủy";
                        default        -> "🟡 Chờ";
                    })
                    .findFirst().orElse("📭 Chưa có phiên");
            return new SimpleStringProperty(auctionStatus);
        });
    }

    @SuppressWarnings("unchecked")
    private void loadMyItems() {
        itemTable.getItems().clear();
        if (currentSeller == null) return;
        Response resp = ServerClient.getInstance().send("GET_ITEMS_BY_SELLER", currentSeller.getId());
        if (resp.isSuccess()) {
            itemTable.getItems().addAll((List<Item>) resp.getData());
        }
    }

    // ── UPLOAD ẢNH ──────────────────────────────────────────────────────

    @FXML
    private void handleChooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn ảnh sản phẩm");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Ảnh", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp")
        );
        Stage stage = (Stage) submitBtn.getScene().getWindow();
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            selectedImagePath = file.toURI().toString();
            try {
                Image img = new Image(selectedImagePath, 160, 120, true, true);
                productImageView.setImage(img);
                if (imagePlaceholder != null) imagePlaceholder.setVisible(false);
                if (imagePathLabel != null) imagePathLabel.setText("✅ " + file.getName());
            } catch (Exception e) {
                if (imagePathLabel != null) imagePathLabel.setText("⚠️ Không tải được ảnh");
            }
        }
    }

    // ── SUBMIT (chỉ tạo mới — không sửa) ───────────────────────────────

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
            setFormError("⚠️ Vui lòng nhập tên và giá khởi điểm!"); return;
        }

        double startPrice;
        int totalSeconds;
        try {
            startPrice = Double.parseDouble(priceStr);
            int h = hStr.isEmpty() ? 0 : Integer.parseInt(hStr);
            int m = mStr.isEmpty() ? 0 : Integer.parseInt(mStr);
            int s = sStr.isEmpty() ? 0 : Integer.parseInt(sStr);
            totalSeconds = h * 3600 + m * 60 + s;
            if (totalSeconds <= 0) totalSeconds = 7200;
        } catch (NumberFormatException e) {
            setFormError("⚠️ Giá hoặc thời gian không hợp lệ!"); return;
        }
        if (startPrice <= 0) { setFormError("⚠️ Giá khởi điểm phải lớn hơn 0!"); return; }

        Item newItem = createItemWithDetails(category, name, description, startPrice);
        if (selectedImagePath != null && !selectedImagePath.isEmpty()) {
            newItem.setImagePath(selectedImagePath);
        }
        newItem.setStatus(Item.itemStatus.ACTIVE);
        ServerClient.getInstance().send("ADD_ITEM", newItem);
        currentSeller.addItem();
        ServerClient.getInstance().send("UPDATE_BALANCE", currentSeller.getId(), currentSeller.getTotalRevenue());

        Auction auction = new Auction(
                newItem.getId(), currentSeller.getId(),
                LocalDateTime.now(),
                LocalDateTime.now().plusSeconds(totalSeconds),
                startPrice);
        auction.setStatus(Auction.AuctionStatus.RUNNING);
        ServerClient.getInstance().send("ADD_AUCTION", auction);

        setFormOk("✅ Đăng thành công! Phiên đã tạo.\n   " + newItem.getCategoryInfo());
        refreshStats(); loadMyItems(); clearForm();
    }

    private Item createItemWithDetails(String category, String name, String desc, double price) {
        return switch (category) {
            case "Electronics" -> {
                String brand = val(brandField, "Chưa rõ");
                int warranty = 12;
                try { if (warrantyField != null) warranty = Integer.parseInt(warrantyField.getText().trim()); } catch (Exception ignored) {}
                Electronics.Condition cond = Electronics.Condition.NEW;
                try { if (conditionCombo != null && conditionCombo.getValue() != null) cond = Electronics.Condition.valueOf(conditionCombo.getValue()); } catch (Exception ignored) {}
                yield ItemFactory.createElectronics(name, desc, price, currentSeller.getId(), brand, warranty, cond);
            }
            case "Art" -> {
                String artist = val(artistField, "Chưa rõ");
                int year = 2024;
                try { if (yearField != null) year = Integer.parseInt(yearField.getText().trim()); } catch (Exception ignored) {}
                String medium = val(mediumField, "Chưa rõ");
                boolean cert = certifiedCheck != null && certifiedCheck.isSelected();
                yield ItemFactory.createArt(name, desc, price, currentSeller.getId(), artist, year, medium, cert);
            }
            case "Vehicle" -> {
                Vehicle.VehicleType vtype = Vehicle.VehicleType.CAR;
                try { if (vehicleTypeCombo != null && vehicleTypeCombo.getValue() != null) vtype = Vehicle.VehicleType.valueOf(vehicleTypeCombo.getValue()); } catch (Exception ignored) {}
                String vbrand = val(vBrandField, "Chưa rõ");
                int vyear = 2024;
                try { if (vYearField != null) vyear = Integer.parseInt(vYearField.getText().trim()); } catch (Exception ignored) {}
                int mileage = 0;
                try { if (mileageField != null) mileage = Integer.parseInt(mileageField.getText().trim()); } catch (Exception ignored) {}
                yield ItemFactory.createVehicle(name, desc, price, currentSeller.getId(), vtype, vbrand, vyear, mileage);
            }
            default -> ItemFactory.createItem(category, name, desc, price, currentSeller.getId());
        };
    }

    private String val(TextField tf, String fallback) {
        if (tf == null) return fallback;
        String t = tf.getText().trim();
        return t.isEmpty() ? fallback : t;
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
        if (vBrandField   != null) vBrandField.clear();
        if (vYearField    != null) vYearField.clear();
        if (certifiedCheck!= null) certifiedCheck.setSelected(false);
        categoryCombo.setValue("Electronics");
        updateCategoryFields("Electronics");
        selectedImagePath = null;
        if (productImageView != null) productImageView.setImage(null);
        if (imagePlaceholder != null) imagePlaceholder.setVisible(true);
        if (imagePathLabel   != null) imagePathLabel.setText("");
        formErrorLabel.setText("");
        formErrorLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 11;");
    }

    private void setFormError(String msg) { formErrorLabel.setText(msg); formErrorLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 11;"); }
    private void setFormOk(String msg)    { formErrorLabel.setText(msg); formErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;"); }

    private void showStyledInfo(String title, String header, String content) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title); a.setHeaderText(header); a.setContentText(content);
        styleAlert(a); a.showAndWait();
    }

    private void styleAlert(Alert a) {
        a.getDialogPane().setStyle(
                "-fx-background-color: #fff; -fx-font-size: 13;" +
                        "-fx-border-color: #e0e0e0; -fx-border-radius: 12; -fx-background-radius: 12;");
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