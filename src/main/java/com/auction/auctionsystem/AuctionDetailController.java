package com.auction.auctionsystem;

import com.auction.model.Auction;
import com.auction.model.BidTransaction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.client.ServerClient;
import com.auction.server.Response;
import java.util.List;
import com.auction.pattern.AutoBidder;
import com.auction.auctionsystem.AuctionListController;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class AuctionDetailController {

    @FXML private Label productIcon;
    @FXML private Label productName;
    @FXML private Label currentPriceLabel;
    @FXML private Label countdownLabel;
    @FXML private Label statusBadge;
    @FXML private Label bidErrorLabel;
    @FXML private Label categoryLabel;
    @FXML private Label sellerLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label bidCountLabel;
    @FXML private Label bidCountLabel2;
    @FXML private TextField bidField;
    @FXML private Button    backButton;
    @FXML private Button    bidButton;

    // FIX: AutoBid inline fields
    @FXML private TextField autoBidMaxField;
    @FXML private TextField autoBidIncrField;
    @FXML private Label     autoBidStatusLabel;

    @FXML private TableView<String[]>           bidHistoryTable;
    @FXML private TableColumn<String[], String> bidderCol;
    @FXML private TableColumn<String[], String> priceCol;
    @FXML private TableColumn<String[], String> timeCol;

    @FXML private LineChart<String, Number> bidChart;
    @FXML private CategoryAxis              xAxis;
    @FXML private NumberAxis                yAxis;

    private long     currentPrice = 5_000_000;
    private int      secondsLeft  = 9_000;
    private int      bidCount     = 0;
    private Timeline countdown;
    private Timeline realtimePoll; // FIX: poll realtime
    private XYChart.Series<String, Number> priceSeries;

    private Bidder  currentBidder;
    private Auction currentAuction;
    private AutoBidder activeAutoBidder = null; // FIX: lưu để hủy

    private String userRole      = "BIDDER";
    private String auctionStatus = "RUNNING";

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML
    public void initialize() {
        setupTable();
        setupChart();
        startCountdown();
        setupBackButton();
        loadBidHistory();
        startRealtimePoll(); // FIX: bắt đầu poll
    }

    // ── PUBLIC API ────────────────────────────────────────────────────────

    public void setData(String[] item) {
        productIcon.setText(item[0]);
        productName.setText(item[1]);
        try { currentPrice = Long.parseLong(item[2].replaceAll("[^0-9]", "")); } catch (Exception ignored) {}
        currentPriceLabel.setText(formatPrice(currentPrice));
        if (categoryLabel    != null && item.length > 5) categoryLabel.setText("📦 " + item[5]);
        if (sellerLabel      != null && item.length > 6) sellerLabel.setText("👤 " + item[6]);
        if (descriptionLabel != null && item.length > 7) descriptionLabel.setText(item[7]);
        secondsLeft   = timeToSeconds(item[3]);
        auctionStatus = item[4];

        switch (item[4]) {
            case "RUNNING" -> { statusBadge.setText("🟢 Đang diễn ra"); statusBadge.setStyle("-fx-background-color: rgba(74,222,128,0.15); -fx-text-fill: #4ade80; -fx-padding: 5 14; -fx-background-radius: 20; -fx-border-color: #4ade80; -fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;"); }
            case "UPCOMING"-> { statusBadge.setText("🔵 Sắp bắt đầu"); statusBadge.setStyle("-fx-background-color: rgba(96,165,250,0.15); -fx-text-fill: #60a5fa; -fx-padding: 5 14; -fx-background-radius: 20; -fx-border-color: #60a5fa; -fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;"); countdownLabel.setText("Chưa bắt đầu"); if (countdown != null) countdown.stop(); }
            default        -> { statusBadge.setText("⚫ Đã kết thúc"); statusBadge.setStyle("-fx-background-color: #f5f5f5; -fx-text-fill: #999; -fx-padding: 5 14; -fx-background-radius: 20; -fx-border-color: #ddd; -fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;"); countdownLabel.setText("Đã kết thúc"); if (countdown != null) countdown.stop(); }
        }
        updateBidFormState();
    }

    public void setBidder(Bidder bidder) {
        this.currentBidder = bidder;
        this.userRole = "BIDDER";
        updateBidFormState();
    }

    // FIX: setAuction sync giá thực + đếm ngược thực + load lịch sử thực
    public void setAuction(Auction auction) {
        this.currentAuction = auction;
        if (auction == null) return;
        currentPrice = (long) auction.getCurrentHighestBid();
        if (currentPriceLabel != null) currentPriceLabel.setText(formatPrice(currentPrice));
        java.time.LocalDateTime end = auction.getEndTime();
        if (end != null) {
            long secs = java.time.Duration.between(java.time.LocalDateTime.now(), end).getSeconds();
            secondsLeft = (int) Math.max(0, secs);
        }
        loadBidHistory();
    }

    public void setReadOnly(String role) { this.userRole = role; updateBidFormState(); }

    // ── REALTIME POLL ─────────────────────────────────────────────────────

    /**
     * FIX: Poll mỗi 1.5 giây để cập nhật giá + lịch sử từ AuctionManager
     * (thay thế cho WebSocket trong môi trường local — dữ liệu được saveData()
     *  bởi các thread đặt giá, poll đọc lại từ RAM singleton).
     */
    @SuppressWarnings("unchecked")
    private void startRealtimePoll() {
        realtimePoll = new Timeline(new KeyFrame(Duration.seconds(1.5), e -> {
            if (currentAuction == null) return;
            // Poll server để lấy dữ liệu mới nhất
            Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", currentAuction.getId());
            if (bResp.isSuccess()) {
                List<BidTransaction> bids = (List<BidTransaction>) bResp.getData();
                if (!bids.isEmpty()) {
                    BidTransaction latest = bids.get(bids.size() - 1);
                    double latestPrice = latest.getAmount();
                    int latestBidCount = bids.size();
                    if (latestPrice != currentPrice || latestBidCount != bidCount) {
                        currentPrice = (long) latestPrice;
                        // Sync bid history vào auction object
                        currentAuction.getBidHistory().clear();
                        currentAuction.getBidHistory().addAll(bids);
                        Platform.runLater(() -> {
                            currentPriceLabel.setText(formatPrice(currentPrice));
                            currentPriceLabel.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #e53935;");
                            loadBidHistory();
                        });
                    }
                }
            }
        }));
        realtimePoll.setCycleCount(Timeline.INDEFINITE);
        realtimePoll.play();
    }

    // ── KHÓA / MỞ FORM ───────────────────────────────────────────────────

    private void updateBidFormState() {
        boolean canBid = "BIDDER".equals(userRole) && "RUNNING".equals(auctionStatus);
        if (bidField  != null) bidField.setDisable(!canBid);
        if (bidButton != null) bidButton.setDisable(!canBid);
        if (autoBidMaxField  != null) autoBidMaxField.setDisable(!canBid);
        if (autoBidIncrField != null) autoBidIncrField.setDisable(!canBid);
        if (!canBid && bidErrorLabel != null) {
            bidErrorLabel.setText("BIDDER".equals(userRole)
                    ? "⛔ Phiên đã kết thúc." : "⛔ Chỉ Bidder mới được đặt giá.");
            bidErrorLabel.setStyle("-fx-text-fill: #e53935; -fx-font-size: 12;");
        }
    }

    // ── TABLE ─────────────────────────────────────────────────────────────

    private void setupTable() {
        bidderCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        priceCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        timeCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[2]));
        bidHistoryTable.setRowFactory(tv -> {
            TableRow<String[]> row = new TableRow<>();
            row.styleProperty().bind(javafx.beans.binding.Bindings
                    .when(row.indexProperty().isEqualTo(0))
                    .then("-fx-background-color: #fff8e6;").otherwise(""));
            return row;
        });
    }

    // FIX: Tải lịch sử thực từ auction — không mock
    private void loadBidHistory() {
        bidHistoryTable.getItems().clear();
        priceSeries.getData().clear();
        bidCount = 0;

        if (currentAuction != null && !currentAuction.getBidHistory().isEmpty()) {
            Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
            @SuppressWarnings("unchecked") List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();
            for (BidTransaction tx : currentAuction.getBidHistory()) {
                String bidderName = tx.getBidderId();
                for (User u : allUsers) {
                    if (u.getId().equals(tx.getBidderId())) { bidderName = u.getFullName(); break; }
                }
                boolean isLeader = tx.getStatus() == BidTransaction.BidStatus.ACTIVE;
                String label = bidderName + (isLeader ? " 🏆" : "");
                String timeStr = tx.getBidTime() != null ? tx.getBidTime().format(TIME_FMT) : "—";
                addBidRowInternal(label, (long) tx.getAmount(), timeStr);
            }
        } else {
            // Fallback mock khi chưa có bid thực
            addBidRowInternal("—", 0, "—");
        }
        updateBidCount();
    }

    private void addBidRowInternal(String bidder, long amount, String time) {
        if (amount > 0) {
            bidHistoryTable.getItems().add(0, new String[]{ bidder, formatPrice(amount), time });
            bidCount++;
            if (priceSeries.getData().size() >= 20) priceSeries.getData().remove(0);
            priceSeries.getData().add(new XYChart.Data<>(time, amount));
        }
    }

    // ── CHART ─────────────────────────────────────────────────────────────

    private void setupChart() {
        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá đấu");
        bidChart.getData().add(priceSeries);
        bidChart.setLegendVisible(false);
        bidChart.setCreateSymbols(true);
        bidChart.setAnimated(false); // tắt animation cho realtime
        yAxis.setForceZeroInRange(false);
        Platform.runLater(() -> {
            bidChart.lookupAll(".chart-series-line").forEach(n -> n.setStyle("-fx-stroke: #e53935; -fx-stroke-width: 2.5px;"));
            bidChart.lookupAll(".chart-line-symbol").forEach(n -> n.setStyle("-fx-background-color: #e53935, white; -fx-background-insets: 0, 2; -fx-background-radius: 6px; -fx-padding: 5px;"));
        });
    }

    // ── COUNTDOWN ─────────────────────────────────────────────────────────

    private void startCountdown() {
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (secondsLeft > 0) {
                secondsLeft--;
                int h = secondsLeft / 3600, m = (secondsLeft % 3600) / 60, s = secondsLeft % 60;
                countdownLabel.setText(String.format("%02d:%02d:%02d", h, m, s));
                countdownLabel.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: "
                        + (secondsLeft <= 60 ? "#e53935;" : secondsLeft <= 300 ? "#f97316;" : "#1a1a2e;"));
            } else {
                countdownLabel.setText("Đã kết thúc");
                countdownLabel.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #aaa;");
                auctionStatus = "FINISHED";
                updateBidFormState();
                countdown.stop();
                if (realtimePoll != null) realtimePoll.stop();
                handleAuctionEnd();
            }
        }));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
    }

    @SuppressWarnings("unchecked")
    private void handleAuctionEnd() {
        if (currentAuction == null) return;
        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        List<Item> allItems = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
        Item auctionItem = allItems.stream().filter(i -> i.getId().equals(currentAuction.getItemId())).findFirst().orElse(null);

        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
        List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();

        Seller auctionSeller = allUsers.stream()
                .filter(u -> u.getId().equals(currentAuction.getSellerId()) && u instanceof Seller)
                .map(u -> (Seller) u).findFirst().orElse(null);
        currentAuction.finish(auctionItem, auctionSeller);
        // Persist kết quả qua server
        ServerClient.getInstance().send("UPDATE_AUCTION", currentAuction);

        String winnerId = currentAuction.getCurrentLeaderId();
        boolean isWinner = currentBidder != null && currentBidder.getId().equals(winnerId);

        Platform.runLater(() -> {
            if (winnerId != null) {
                String winnerName = winnerId;
                for (User u : allUsers)
                    if (u.getId().equals(winnerId)) { winnerName = u.getFullName(); break; }

                // FIX: Popup đẹp
                showStyledAlert(
                        isWinner ? Alert.AlertType.INFORMATION : Alert.AlertType.INFORMATION,
                        isWinner ? "🏆 Chúc mừng!" : "Phiên đã kết thúc",
                        isWinner ? "Bạn đã thắng!" : "Người thắng: " + winnerName,
                        isWinner
                                ? "🎉 Chúc mừng " + (currentBidder != null ? currentBidder.getFullName() : "") + "!\n\n"
                                + "Sản phẩm: " + productName.getText() + "\n"
                                + "Giá thắng: " + formatPrice((long) currentAuction.getCurrentHighestBid())
                                : "Người thắng: " + winnerName + "\n"
                                + "Giá thắng: " + formatPrice((long) currentAuction.getCurrentHighestBid())
                );
            } else {
                showStyledAlert(Alert.AlertType.INFORMATION,
                        "Phiên đã kết thúc", "Không có người đặt giá",
                        "Phiên đấu giá kết thúc mà không có ai đặt giá.");
            }
        });
    }

    // ── BACK ─────────────────────────────────────────────────────────────

    private void setupBackButton() {
        backButton.setOnAction(event -> {
            if (countdown     != null) countdown.stop();
            if (realtimePoll  != null) realtimePoll.stop();
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/auctionsystem/auction-list-view.fxml"));
                Scene scene = new Scene(loader.load(), 1100, 700);
                AuctionListController ctrl = loader.getController();
                if (currentBidder != null) ctrl.setBidder(currentBidder);
                if (!"BIDDER".equals(userRole)) ctrl.setRole(userRole);
                Stage stage = (Stage) backButton.getScene().getWindow();
                stage.setScene(scene); stage.show();
            } catch (IOException e) { e.printStackTrace(); }
        });
    }

    // ── ĐẶT GIÁ ─────────────────────────────────────────────────────────

    @FXML
    private void handleBid() {
        if (!"BIDDER".equals(userRole)) { showError("⛔ Chỉ Bidder mới được đặt giá!"); return; }
        if (!"RUNNING".equals(auctionStatus)) { showError("⛔ Phiên đã kết thúc!"); return; }
        String input = bidField.getText().trim();
        if (input.isEmpty()) { showError("⚠️ Vui lòng nhập giá!"); return; }

        try {
            long bidAmount = Long.parseLong(input.replaceAll("[^0-9]", ""));
            if (bidAmount <= currentPrice) { showError("⚠️ Giá phải cao hơn " + formatPrice(currentPrice) + "!"); return; }
            if (currentBidder != null && currentBidder.getBalance() < bidAmount) { showError("⚠️ Số dư không đủ! Hiện có: " + formatPrice((long) currentBidder.getBalance())); return; }

            // Gọi model TRƯỚC — chỉ cập nhật UI nếu được chấp nhận
            boolean accepted = false;
            if (currentAuction != null) {
                String id = currentBidder != null ? currentBidder.getId() : "guest";
                accepted = currentAuction.placeBid(id, bidAmount, currentBidder);
                if (accepted) {
                    // Persist bid + auction state qua server
                    BidTransaction newBid = currentAuction.getBidHistory().isEmpty()
                            ? null : currentAuction.getBidHistory().get(currentAuction.getBidHistory().size() - 1);
                    if (newBid != null) ServerClient.getInstance().send("PLACE_BID", newBid);
                    ServerClient.getInstance().send("UPDATE_AUCTION", currentAuction);
                    if (currentBidder != null)
                        ServerClient.getInstance().send("UPDATE_BALANCE", currentBidder.getId(), currentBidder.getBalance());
                }
            } else {
                accepted = true;
            }

            if (!accepted) { showError("⚠️ Đặt giá thất bại! Kiểm tra quy tắc hoặc số dư."); return; }

            currentPrice = bidAmount;
            currentPriceLabel.setText(formatPrice(currentPrice));
            currentPriceLabel.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #2e7d32;");
            new Timeline(new KeyFrame(Duration.seconds(1.5), ev ->
                    currentPriceLabel.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #e67e00;")
            )).play();

            loadBidHistory(); // reload ngay
            bidField.clear();
            bidErrorLabel.setText("✅ Đặt giá thành công! Bạn đang dẫn đầu.");
            bidErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");

        } catch (NumberFormatException e) { showError("⚠️ Giá không hợp lệ! Chỉ nhập số."); }
    }

    // FIX: AutoBid inline tại màn hình đấu giá
    @FXML
    private void handleEnableAutoBid() {
        if (!"BIDDER".equals(userRole)) { setAutoBidStatus("⛔ Chỉ Bidder mới dùng được.", false); return; }
        if (currentAuction == null)      { setAutoBidStatus("⛔ Chưa có phiên.", false); return; }
        if (autoBidMaxField == null || autoBidIncrField == null) return;

        String maxStr  = autoBidMaxField.getText().trim();
        String incrStr = autoBidIncrField.getText().trim();
        if (maxStr.isEmpty() || incrStr.isEmpty()) { setAutoBidStatus("⚠️ Điền đủ Giá tối đa và Bước giá.", false); return; }

        try {
            double maxBid    = Double.parseDouble(maxStr.replaceAll("[^0-9.]", ""));
            double increment = Double.parseDouble(incrStr.replaceAll("[^0-9.]", ""));
            if (maxBid <= currentPrice)    { setAutoBidStatus("⚠️ Giá tối đa phải > giá hiện tại.", false); return; }
            if (increment <= 0)            { setAutoBidStatus("⚠️ Bước giá phải > 0.", false); return; }
            if (currentBidder == null)     { setAutoBidStatus("⚠️ Chưa đăng nhập.", false); return; }

            // Hủy AutoBidder cũ nếu có
            if (activeAutoBidder != null) currentAuction.removeObserver(activeAutoBidder);

            activeAutoBidder = new AutoBidder(
                    currentBidder.getId(), currentBidder.getFullName(),
                    maxBid, increment, currentAuction, currentBidder);
            currentAuction.addObserver(activeAutoBidder);

            setAutoBidStatus("✅ Auto-Bid bật!\n   Max: " + formatPrice((long) maxBid)
                    + " | Bước: " + formatPrice((long) increment), true);
        } catch (NumberFormatException e) {
            setAutoBidStatus("⚠️ Nhập số hợp lệ.", false);
        }
    }

    @FXML
    private void handleDisableAutoBid() {
        if (activeAutoBidder != null && currentAuction != null) {
            currentAuction.removeObserver(activeAutoBidder);
            activeAutoBidder = null;
            setAutoBidStatus("🛑 Đã hủy Auto-Bid.", true);
        } else {
            setAutoBidStatus("ℹ️ Chưa có Auto-Bid nào đang chạy.", true);
        }
    }

    // ── HELPERS ──────────────────────────────────────────────────────────

    private void showError(String msg) {
        if (bidErrorLabel != null) { bidErrorLabel.setText(msg); bidErrorLabel.setStyle("-fx-text-fill: #e53935; -fx-font-size: 11;"); }
    }

    private void setAutoBidStatus(String msg, boolean ok) {
        if (autoBidStatusLabel != null) {
            autoBidStatusLabel.setText(msg);
            autoBidStatusLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + (ok ? "#2e7d32;" : "#e53935;"));
        }
    }

    // FIX: Popup đẹp hơn với style card
    private void showStyledAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.getDialogPane().setStyle(
                "-fx-background-color: #ffffff;" +
                        "-fx-font-size: 13px;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-radius: 14;" +
                        "-fx-border-color: #e0e0e0;" +
                        "-fx-border-width: 1;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 20, 0, 0, 6);");
        alert.getDialogPane().lookupButton(ButtonType.OK)
                .setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                        "-fx-background-radius: 8; -fx-padding: 8 22; -fx-cursor: hand;");
        alert.showAndWait();
    }

    private void updateBidCount() {
        String text = bidCount + " lượt";
        if (bidCountLabel  != null) bidCountLabel.setText(text);
        if (bidCountLabel2 != null) bidCountLabel2.setText(text);
    }

    private String formatPrice(long price) { return String.format("%,d đ", price); }

    private int timeToSeconds(String time) {
        try {
            String[] parts = time.split(":");
            return Integer.parseInt(parts[0]) * 3600 + Integer.parseInt(parts[1]) * 60 + Integer.parseInt(parts[2]);
        } catch (Exception e) { return 0; }
    }
}