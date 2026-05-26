package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.item.*;
import com.auction.model.user.Seller;
import com.auction.client.ServerClient;
import com.auction.server.Response;
import java.util.List;
import com.auction.model.user.User;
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
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.util.Duration;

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
    @FXML private TableColumn<Item, String> itemActionCol;
    @FXML private TableColumn<Item, String> itemWinnerCol;
    @FXML private TableColumn<Item, String> itemFinalPriceCol;

    // Bảng chi tiết doanh thu
    @FXML private TableView<Auction>           revAuctionTable;
    @FXML private TableColumn<Auction, String> revItemNameCol;
    @FXML private TableColumn<Auction, String> revWinnerCol;
    @FXML private TableColumn<Auction, String> revFinalPriceCol;
    @FXML private TableColumn<Auction, String> revStatusCol;

    @FXML private TextField        itemNameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField        startPriceField;
    @FXML private TextField        hoursField;
    @FXML private TextField        minutesField;
    @FXML private TextField        secondsField;
    @FXML private TextField        delayHoursField;
    @FXML private TextField        delayMinutesField;
    @FXML private TextField        delaySecondsField;
    @FXML private TextArea         descriptionArea;
    @FXML private Button           submitBtn;

    // Sidebar nav buttons for active-state tracking
    @FXML private Button           navMyItemsBtn;
    @FXML private Button           navAddItemBtn;
    @FXML private Button           navRevenueBtn;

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


    @FXML private ImageView productImageView;
    @FXML private Label     imagePlaceholder;
    @FXML private Label     imagePathLabel;
    private byte[] selectedImageData = null;  // lưu ảnh dạng byte[] sau khi resize
    private Timeline refreshTimer;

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
        startAutoRefresh();
    }

    // ── NAVIGATION ──────────────────────────────────────────────────────

    @FXML private void handleLogout() { navigateTo("/auctionsystem/login-view.fxml", AUTH_WIDTH, AUTH_HEIGHT); }

    // ── SIDEBAR ─────────────────────────────────────────────────────────

    private static final String STYLE_NAV_ACTIVE =
            "-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                    "-fx-background-radius: 8; -fx-padding: 10 14;" +
                    "-fx-cursor: hand; -fx-font-size: 12; -fx-alignment: CENTER_LEFT;";
    private static final String STYLE_NAV_INACTIVE =
            "-fx-background-color: transparent; -fx-text-fill: #444;" +
                    "-fx-background-radius: 8; -fx-padding: 10 14;" +
                    "-fx-cursor: hand; -fx-font-size: 12; -fx-alignment: CENTER_LEFT;";

    private void setActiveNav(Button active) {
        if (navMyItemsBtn != null) navMyItemsBtn.setStyle(STYLE_NAV_INACTIVE);
        if (navAddItemBtn != null) navAddItemBtn.setStyle(STYLE_NAV_INACTIVE);
        if (navRevenueBtn != null) navRevenueBtn.setStyle(STYLE_NAV_INACTIVE);
        if (active != null) active.setStyle(STYLE_NAV_ACTIVE);
    }

    @FXML private void showMyItems() {
        pageTitleLabel.setText("📦 Sản phẩm của tôi");
        showPane(itemListPane); hidePane(addItemPane); hidePane(revenuePane);
        setActiveNav(navMyItemsBtn);
        loadMyItems();
    }

    @FXML private void showAddForm() {
        formTitleLabel.setText("➕ Đăng sản phẩm mới");
        submitBtn.setText("✅ Đăng sản phẩm");
        clearForm();
        hidePane(itemListPane); showPane(addItemPane); hidePane(revenuePane);
        setActiveNav(navAddItemBtn);
    }

    @FXML private void showRevenue() {
        pageTitleLabel.setText("💰 Thống kê doanh thu");
        hidePane(itemListPane); hidePane(addItemPane); showPane(revenuePane);
        setActiveNav(navRevenueBtn);

        Response aResp = ServerClient.getInstance().send("GET_AUCTIONS_BY_SELLER", currentSeller.getId());
        @SuppressWarnings("unchecked")
        List<Auction> myAuctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : List.of();

        // Lấy số sản phẩm thực tế từ server (không dùng counter local có thể sai)
        Response iRespCount = ServerClient.getInstance().send("GET_ITEMS_BY_SELLER", currentSeller.getId());
        @SuppressWarnings("unchecked")
        List<Item> myItems = iRespCount.isSuccess() ? (List<Item>) iRespCount.getData() : List.of();
        int itemCount = myItems.size();

        // Chỉ đếm auction MỚI NHẤT của mỗi item đang RUNNING
        // tránh đếm auction cũ đã bị hủy/thay thế nhưng status vẫn còn RUNNING trong memory
        long activeCount = myItems.stream()
                .map(item -> myAuctions.stream()
                        .filter(a -> a.getItemId().equals(item.getId()))
                        .max(java.util.Comparator.comparing(Auction::getEndTime))
                        .orElse(null))
                .filter(a -> a != null && a.getStatus() == Auction.AuctionStatus.RUNNING)
                .count();

        // Tính doanh thu thực tế từ các phiên FINISHED/PAID
        double revenue = myAuctions.stream()
                .filter(a -> (a.getStatus() == Auction.AuctionStatus.FINISHED
                        || a.getStatus() == Auction.AuctionStatus.PAID)
                        && a.getCurrentLeaderId() != null
                        && !a.getCurrentLeaderId().isBlank())
                .mapToDouble(Auction::getCurrentHighestBid)
                .sum();

        revItemCountLabel.setText(String.valueOf(itemCount));
        revTotalLabel.setText(String.format("%,.0f đ", revenue));
        revActiveLabel.setText(String.valueOf(activeCount));

        // Load bảng chi tiết doanh thu
        loadRevenueTable(myAuctions);
    }

    @SuppressWarnings("unchecked")
    private void loadRevenueTable(List<Auction> myAuctions) {
        if (revAuctionTable == null) return;

        // Lấy tất cả items + users 1 lần
        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
        List<Item> allItems = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
        List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();

        revItemNameCol.setCellValueFactory(d -> {
            Item item = allItems.stream().filter(i -> i.getId().equals(d.getValue().getItemId())).findFirst().orElse(null);
            return new SimpleStringProperty(item != null ? item.getName() : "ID: " + d.getValue().getItemId());
        });

        revWinnerCol.setCellValueFactory(d -> {
            String wid = d.getValue().getCurrentLeaderId();
            if (wid == null || wid.isBlank()) return new SimpleStringProperty("—");
            String name = allUsers.stream().filter(u -> u.getId().equals(wid))
                    .map(User::getFullName).findFirst().orElse(wid);
            return new SimpleStringProperty("🏆 " + name);
        });

        revFinalPriceCol.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getCurrentHighestBid())));

        revStatusCol.setCellValueFactory(d -> new SimpleStringProperty(
                switch (d.getValue().getStatus()) {
                    case FINISHED -> "✅ Đã kết thúc";
                    case PAID     -> "💳 Đã thanh toán";
                    default       -> d.getValue().getStatus().toString();
                }));

        // Chỉ hiện phiên đã kết thúc VÀ có người đặt giá (currentLeaderId != null)
        List<Auction> finished = myAuctions.stream()
                .filter(a -> (a.getStatus() == Auction.AuctionStatus.FINISHED
                        || a.getStatus() == Auction.AuctionStatus.PAID)
                        && a.getCurrentLeaderId() != null
                        && !a.getCurrentLeaderId().isBlank())
                .collect(Collectors.toList());
        revAuctionTable.getItems().setAll(finished);
    }



    @FXML private void hideForm() {
        showPane(itemListPane); hidePane(addItemPane); hidePane(revenuePane);
    }

    // ── TABLE — FIX: Seller CHỈ XEM, không có nút sửa/xóa ──────────────

    private void setupTable() {
        itemNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        itemCategoryCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getClass().getSimpleName()));
        itemStartPriceCol.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.0f đ", d.getValue().getStartingPrice())));

        // Các cột auction/winner/finalPrice được bind khi loadMyItems() gọi refreshTableColumns()
        // để tránh N+1 query mỗi khi JavaFX render từng cell
    }

    /**
     * Gọi 1 lần GET_ALL_AUCTIONS + GET_ALL_USERS rồi bind vào cột —
     * thay vì gọi server trong từng CellValueFactory (N+1 per row).
     */
    @SuppressWarnings("unchecked")

    /**
     * Lấy auction mới nhất của item (theo endTime lớn nhất).
     * Tránh trường hợp item có nhiều auction (hủy rồi đăng lại)
     * mà findFirst() trả về auction cũ còn RUNNING.
     */
    private Auction latestAuction(String itemId, List<Auction> allAuctions) {
        return allAuctions.stream()
                .filter(a -> a.getItemId().equals(itemId))
                .max(java.util.Comparator.comparing(Auction::getEndTime))
                .orElse(null);
    }

    private void refreshTableColumns() {
        Response aRespCol = ServerClient.getInstance().send("GET_ALL_AUCTIONS");
        Response uRespCol = ServerClient.getInstance().send("GET_ALL_USERS");
        List<Auction> allAuctions = aRespCol.isSuccess() ? (List<Auction>) aRespCol.getData() : List.of();
        List<User>    allUsers    = uRespCol.isSuccess() ? (List<User>)    uRespCol.getData() : List.of();

        // ── Sắp xếp: RUNNING → OPEN → FINISHED/khác ──────────────────────
        int RANK_RUNNING = 0, RANK_OPEN = 1, RANK_OTHER = 2;
        java.util.function.Function<Item, Integer> rankFn = item -> {
            Auction a = latestAuction(item.getId(), allAuctions);
            if (a == null) return RANK_OTHER;
            return switch (a.getStatus()) {
                case RUNNING -> RANK_RUNNING;
                case OPEN    -> RANK_OPEN;
                default      -> RANK_OTHER;
            };
        };
        java.util.List<Item> sorted = new java.util.ArrayList<>(itemTable.getItems());
        sorted.sort(java.util.Comparator.comparingInt(rankFn::apply));
        itemTable.getItems().setAll(sorted);

        // ── CellValueFactory ──────────────────────────────────────────────
        itemActionCol.setCellValueFactory(d -> {
            String itemId = d.getValue().getId();
            Auction latest = latestAuction(itemId, allAuctions);
            String auctionStatus = latest == null ? "NONE" : switch (latest.getStatus()) {
                case RUNNING   -> "RUNNING";
                case OPEN      -> "OPEN";
                case FINISHED,
                     PAID      -> "FINISHED";
                case CANCELLED -> "CANCELLED";
                default        -> "NONE";
            };
            return new SimpleStringProperty(auctionStatus);
        });

        // ── CellFactory: màu sắc theo trạng thái ─────────────────────────
        itemActionCol.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setStyle(""); return; }
                switch (val) {
                    case "RUNNING"   -> { setText("● Đang đấu giá");
                        setStyle("-fx-text-fill: #1b7a34; -fx-font-weight: bold;"); }
                    case "OPEN"      -> { setText("● Sắp diễn ra");
                        setStyle("-fx-text-fill: #1565c0; -fx-font-weight: bold;"); }
                    case "FINISHED"  -> { setText("● Đã kết thúc");
                        setStyle("-fx-text-fill: #888888;"); }
                    case "CANCELLED" -> { setText("● Đã hủy");
                        setStyle("-fx-text-fill: #c62828;"); }
                    default          -> { setText("● Chưa có phiên");
                        setStyle("-fx-text-fill: #aaaaaa;"); }
                }
            }
        });

        itemWinnerCol.setCellValueFactory(d -> {
            String itemId = d.getValue().getId();
            Auction latest = latestAuction(itemId, allAuctions);
            if (latest == null || (latest.getStatus() != Auction.AuctionStatus.FINISHED
                    && latest.getStatus() != Auction.AuctionStatus.PAID))
                return new SimpleStringProperty("—");
            String wid = latest.getCurrentLeaderId();
            if (wid == null || wid.isBlank()) return new SimpleStringProperty("—");
            String name = allUsers.stream().filter(u -> u.getId().equals(wid))
                    .map(User::getFullName).findFirst().orElse(wid);
            return new SimpleStringProperty("🏆 " + name);
        });

        itemFinalPriceCol.setCellValueFactory(d -> {
            String itemId = d.getValue().getId();
            Auction latest = latestAuction(itemId, allAuctions);
            if (latest == null || (latest.getStatus() != Auction.AuctionStatus.FINISHED
                    && latest.getStatus() != Auction.AuctionStatus.PAID))
                return new SimpleStringProperty("—");
            return new SimpleStringProperty(String.format("%,.0f đ", latest.getCurrentHighestBid()));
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
        // Rebind các cột auction/winner/price với data fetch 1 lần duy nhất
        refreshTableColumns();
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
        if (file == null) return;

        try {
            // 1. Đọc ảnh gốc
            java.awt.image.BufferedImage original = javax.imageio.ImageIO.read(file);
            if (original == null) {
                if (imagePathLabel != null) imagePathLabel.setText("⚠️ File không hợp lệ");
                return;
            }

            // 2. Resize cố định 400×300 (fill, giữ tỉ lệ bằng crop giữa)
            java.awt.image.BufferedImage resized = resizeAndCrop(original, 400, 300);

            // 3. Nén thành JPEG byte[] (chất lượng 85%)
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageWriter writer = javax.imageio.ImageIO.getImageWritersByFormatName("jpeg").next();
            javax.imageio.ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.85f);
            writer.setOutput(javax.imageio.ImageIO.createImageOutputStream(baos));
            writer.write(null, new javax.imageio.IIOImage(resized, null, null), param);
            writer.dispose();

            selectedImageData = baos.toByteArray();

            // 4. Preview trong UI từ byte[] (không cần path)
            javafx.scene.image.Image preview = new javafx.scene.image.Image(
                    new java.io.ByteArrayInputStream(selectedImageData), 160, 120, true, true);
            productImageView.setImage(preview);
            if (imagePlaceholder != null) imagePlaceholder.setVisible(false);
            if (imagePathLabel   != null) imagePathLabel.setText(
                    "✅ " + file.getName() + " (" + (selectedImageData.length / 1024) + " KB)");

        } catch (Exception e) {
            if (imagePathLabel != null) imagePathLabel.setText("⚠️ Không tải được ảnh");
            e.printStackTrace();
        }
    }

    /** Resize ảnh về đúng kích thước width×height, crop ở giữa để giữ tỉ lệ. */
    private java.awt.image.BufferedImage resizeAndCrop(java.awt.image.BufferedImage src, int w, int h) {
        double srcRatio = (double) src.getWidth() / src.getHeight();
        double dstRatio = (double) w / h;
        int scaledW, scaledH, cropX, cropY;
        if (srcRatio > dstRatio) {
            scaledH = h; scaledW = (int)(h * srcRatio);
            cropX = (scaledW - w) / 2; cropY = 0;
        } else {
            scaledW = w; scaledH = (int)(w / srcRatio);
            cropX = 0; cropY = (scaledH - h) / 2;
        }
        java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(scaledW, scaledH, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, scaledW, scaledH, null);
        g.dispose();
        return scaled.getSubimage(cropX, cropY, w, h);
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

        String dhStr = delayHoursField   != null ? delayHoursField.getText().trim()   : "0";
        String dmStr = delayMinutesField != null ? delayMinutesField.getText().trim() : "0";
        String dsStr = delaySecondsField != null ? delaySecondsField.getText().trim() : "0";

        if (name.isEmpty() || priceStr.isEmpty()) {
            setFormError("⚠️ Vui lòng nhập tên và giá khởi điểm!"); return;
        }

        double startPrice;
        int totalSeconds;
        int delaySeconds;
        try {
            startPrice = Double.parseDouble(priceStr);
            int h = hStr.isEmpty() ? 0 : Integer.parseInt(hStr);
            int m = mStr.isEmpty() ? 0 : Integer.parseInt(mStr);
            int s = sStr.isEmpty() ? 0 : Integer.parseInt(sStr);
            totalSeconds = h * 3600 + m * 60 + s;
            if (totalSeconds <= 0) totalSeconds = 7200;

            int dh = dhStr.isEmpty() ? 0 : Integer.parseInt(dhStr);
            int dm = dmStr.isEmpty() ? 0 : Integer.parseInt(dmStr);
            int ds = dsStr.isEmpty() ? 0 : Integer.parseInt(dsStr);
            delaySeconds = dh * 3600 + dm * 60 + ds;
        } catch (NumberFormatException e) {
            setFormError("⚠️ Giá hoặc thời gian không hợp lệ!"); return;
        }
        if (startPrice <= 0) { setFormError("⚠️ Giá khởi điểm phải lớn hơn 0!"); return; }

        Item newItem = createItemWithDetails(category, name, description, startPrice);
        if (selectedImageData != null) {
            newItem.setImageData(selectedImageData);
        }
        newItem.setStatus(Item.ItemStatus.ACTIVE);
        ServerClient.getInstance().send("ADD_ITEM", newItem);
        currentSeller.addItem();
        ServerClient.getInstance().send("UPDATE_BALANCE", currentSeller.getId(), currentSeller.getTotalRevenue());

        LocalDateTime auctionStart = LocalDateTime.now().plusSeconds(delaySeconds);
        LocalDateTime auctionEnd   = auctionStart.plusSeconds(totalSeconds);
        Auction auction = new Auction(
                newItem.getId(), currentSeller.getId(),
                auctionStart,
                auctionEnd,
                startPrice);
        auction.setStatus(delaySeconds > 0 ? Auction.AuctionStatus.OPEN : Auction.AuctionStatus.RUNNING);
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

    @SuppressWarnings("unchecked")
    private void refreshStats() {
        // Lấy số sản phẩm thực tế từ server
        int count = 0;
        if (currentSeller != null) {
            Response iResp = ServerClient.getInstance().send("GET_ITEMS_BY_SELLER", currentSeller.getId());
            @SuppressWarnings("unchecked")
            List<Item> items = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
            count = items.size();
        }
        double rev = 0;
        if (currentSeller != null) {
            Response aResp = ServerClient.getInstance().send("GET_AUCTIONS_BY_SELLER", currentSeller.getId());
            List<Auction> myAuctions = aResp.isSuccess() ? (List<Auction>) aResp.getData() : List.of();
            rev = myAuctions.stream()
                    .filter(a -> (a.getStatus() == Auction.AuctionStatus.FINISHED
                            || a.getStatus() == Auction.AuctionStatus.PAID)
                            && a.getCurrentLeaderId() != null
                            && !a.getCurrentLeaderId().isBlank())
                    .mapToDouble(Auction::getCurrentHighestBid)
                    .sum();
        }
        itemCountLabel.setText("📦 Sản phẩm: " + count);
        revenueLabel.setText("💰 Doanh thu: " + String.format("%,.0f đ", rev));
    }

    private void clearForm() {
        itemNameField.clear(); startPriceField.clear(); descriptionArea.clear();
        if (hoursField        != null) hoursField.clear();
        if (minutesField      != null) minutesField.clear();
        if (secondsField      != null) secondsField.clear();
        if (delayHoursField   != null) delayHoursField.clear();
        if (delayMinutesField != null) delayMinutesField.clear();
        if (delaySecondsField != null) delaySecondsField.clear();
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
        selectedImageData = null;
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

    // Cache trạng thái cũ của table để phát hiện thay đổi — tránh nhấp nháy
    private String lastTableStateHash = "";

    /** Auto-refresh trạng thái phiên mỗi 1 giây — chỉ update UI khi có thay đổi */
    private void startAutoRefresh() {
        if (refreshTimer != null) refreshTimer.stop();
        refreshTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (currentSeller == null) return;
            // Luôn check dù đang ở tab nào — để trạng thái tự chuyển khi hết giờ
            new Thread(() -> {
                try {
                    Response aRespChk = ServerClient.getInstance().send("GET_AUCTIONS_BY_SELLER", currentSeller.getId());
                    @SuppressWarnings("unchecked")
                    java.util.List<Auction> aucs = aRespChk.isSuccess()
                            ? (java.util.List<Auction>) aRespChk.getData() : java.util.List.of();

                    // Tạo hash trạng thái: auctionId+status+price của từng phiên
                    StringBuilder sb = new StringBuilder();
                    for (Auction a : aucs) {
                        // Kiểm tra xem OPEN có nên chuyển RUNNING không
                        if (a.getStatus() == Auction.AuctionStatus.OPEN
                                && a.getStartTime() != null
                                && java.time.LocalDateTime.now().isAfter(a.getStartTime())) {
                            a.setStatus(Auction.AuctionStatus.RUNNING);
                            ServerClient.getInstance().send("UPDATE_AUCTION_STATUS",
                                    a.getId(), Auction.AuctionStatus.RUNNING);
                        }
                        // Kiểm tra RUNNING có hết giờ không
                        if (a.getStatus() == Auction.AuctionStatus.RUNNING
                                && a.getEndTime() != null
                                && java.time.LocalDateTime.now().isAfter(a.getEndTime())) {
                            a.setStatus(Auction.AuctionStatus.FINISHED);
                            ServerClient.getInstance().send("UPDATE_AUCTION_STATUS",
                                    a.getId(), Auction.AuctionStatus.FINISHED);
                        }
                        sb.append(a.getId()).append(a.getStatus()).append((long)a.getCurrentHighestBid()).append(";");
                    }
                    String newHash = sb.toString();

                    if (newHash.equals(lastTableStateHash)) return; // Không có gì thay đổi
                    lastTableStateHash = newHash;

                    // Có thay đổi → update UI
                    Platform.runLater(() -> {
                        if (itemListPane != null && itemListPane.isVisible()) {
                            refreshTableColumns();
                        }
                        if (revenuePane != null && revenuePane.isVisible()) {
                            showRevenue();
                        }
                    });
                } catch (Exception ex) { ex.printStackTrace(); }
            }, "seller-refresh").start();
        }));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    /** Rebind cột Trạng thái phiên / Người thắng / Giá cuối với data mới — không reload toàn bảng */

    private void navigateTo(String fxml, int w, int h) {
        if (refreshTimer != null) refreshTimer.stop();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load(), w, h);
            Stage stage = (Stage) itemTable.getScene().getWindow();
            stage.setScene(scene); stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}