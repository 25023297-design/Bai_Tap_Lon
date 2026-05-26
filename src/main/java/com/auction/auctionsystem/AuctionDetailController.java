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

    private long     currentPrice = 0;
    private int      secondsLeft  = 0;
    // bidCount = số bid đang hiện trong bảng (dùng để poll phát hiện bid mới)
    private volatile int      bidCount     = 0;
    private Timeline countdown;
    private Timeline realtimePoll;
    private XYChart.Series<String, Number> priceSeries;

    private Bidder     currentBidder;
    private Auction    currentAuction;


    private String  userRole      = "BIDDER";
    private volatile boolean autoBidActive = false; // track trạng thái UI
    private String auctionStatus = "RUNNING";

    // Config autobid local — để client tự thực hiện khi poll thấy bị outbid
    private volatile double autoBidMax        = 0;
    private volatile double autoBidIncrement  = 0;
    // Giá mình vừa autobid lần cuối — tránh fire trùng khi DB chưa kịp update
    private volatile double lastAutoBidPlaced = 0;


    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    // ── INIT ──────────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        // Reset trạng thái auto-bid mỗi khi màn hình được tạo mới
        bidCount      = 0;
        setupTable();
        setupChart();
        startCountdown();
        setupBackButton();
        // KHÔNG gọi loadBidHistory() ở đây — sẽ được gọi trong setAuction()
        // để tránh load 2 lần (initialize + setAuction)
        startRealtimePoll();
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
        auctionStatus = item[4];

        switch (item[4]) {
            case "RUNNING"  -> { statusBadge.setText("🟢 Đang diễn ra"); statusBadge.setStyle(badgeStyle("#4ade80")); }
            case "UPCOMING" -> { statusBadge.setText("🔵 Sắp bắt đầu"); statusBadge.setStyle(badgeStyle("#60a5fa")); countdownLabel.setText("Chưa bắt đầu"); if (countdown != null) countdown.stop(); }
            default         -> { statusBadge.setText("⚫ Đã kết thúc");  statusBadge.setStyle("-fx-background-color: #f5f5f5; -fx-text-fill: #999; -fx-padding: 5 14; -fx-background-radius: 20; -fx-border-color: #ddd; -fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;"); countdownLabel.setText("Đã kết thúc"); if (countdown != null) countdown.stop(); }
        }
        updateBidFormState();
    }

    public void setBidder(Bidder bidder) {
        this.currentBidder = bidder;
        this.userRole = "BIDDER";
        updateBidFormState();
    }

    public void setAuction(Auction auction) {
        this.currentAuction = auction;
        if (auction == null) return;

        currentPrice = (long) auction.getCurrentHighestBid();
        if (currentPriceLabel != null) currentPriceLabel.setText(formatPrice(currentPrice));

        // Khôi phục autobid config từ DB nếu đang active (VD: thoát vào lại màn hình)
        if (currentBidder != null) {
            new Thread(() -> {
                Response cfgResp = ServerClient.getInstance().send(
                        "GET_AUTO_BID_CONFIG", auction.getId(), currentBidder.getId());
                if (cfgResp.isSuccess() && cfgResp.getData() instanceof double[] cfg) {
                    Platform.runLater(() -> {
                        autoBidMax       = cfg[0];
                        autoBidIncrement = cfg[1];
                        autoBidActive    = true;
                        setAutoBidStatus("✅ Auto-Bid đang bật\n   Max: " + formatPrice((long) cfg[0])
                                + " | Bước: " + formatPrice((long) cfg[1]), true);
                        if (autoBidMaxField  != null) autoBidMaxField.setText(String.valueOf((long) cfg[0]));
                        if (autoBidIncrField != null) autoBidIncrField.setText(String.valueOf((long) cfg[1]));
                    });
                }
            }, "restore-autobid").start();
        }


        new Thread(() -> {
            Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
            Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
            @SuppressWarnings("unchecked")
            List<Item> allItems = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
            @SuppressWarnings("unchecked")
            List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();
            Item item = allItems.stream()
                    .filter(i -> i.getId().equals(auction.getItemId()))
                    .findFirst().orElse(null);
            String sellerName = allUsers.stream()
                    .filter(u -> u.getId().equals(auction.getSellerId()))
                    .map(User::getFullName).findFirst().orElse("—");
            Platform.runLater(() -> {
                if (item != null) {
                    if (productName      != null) productName.setText(item.getName());
                    if (productIcon      != null) productIcon.setText("\uD83D\uDCE6");
                    if (categoryLabel    != null) categoryLabel.setText("\uD83D\uDCE6 " + item.getClass().getSimpleName());
                    if (descriptionLabel != null) descriptionLabel.setText(item.getDescription() != null ? item.getDescription() : "");
                }
                if (sellerLabel != null) sellerLabel.setText("\uD83D\uDC64 " + sellerName);
            });
        }, "fetch-item-info").start();

        switch (auction.getStatus()) {
            case RUNNING -> {
                auctionStatus = "RUNNING";
                java.time.LocalDateTime end = auction.getEndTime();
                if (end != null) {
                    long secs = java.time.Duration.between(java.time.LocalDateTime.now(), end).getSeconds();
                    secondsLeft = (int) Math.max(0, secs);
                }
                if (statusBadge != null) { statusBadge.setText("🟢 Đang diễn ra"); statusBadge.setStyle(badgeStyle("#4ade80")); }
            }
            case OPEN -> {
                auctionStatus = "UPCOMING";
                java.time.LocalDateTime start = auction.getStartTime();
                if (start != null) {
                    long secsToStart = java.time.Duration.between(java.time.LocalDateTime.now(), start).getSeconds();
                    if (secsToStart > 0 && countdownLabel != null)
                        countdownLabel.setText("Bắt đầu sau: " + String.format("%02d:%02d:%02d",
                                secsToStart / 3600, (secsToStart % 3600) / 60, secsToStart % 60));
                    else if (countdownLabel != null)
                        countdownLabel.setText("Sắp bắt đầu");
                }
                if (statusBadge != null) { statusBadge.setText("🔵 Sắp bắt đầu"); statusBadge.setStyle(badgeStyle("#60a5fa")); }
                if (countdown != null) countdown.stop();
            }
            case FINISHED, PAID -> {
                auctionStatus = "FINISHED";
                secondsLeft = 0;
                if (statusBadge   != null) { statusBadge.setText("⚫ Đã kết thúc"); statusBadge.setStyle("-fx-background-color: #f5f5f5; -fx-text-fill: #999; -fx-padding: 5 14; -fx-background-radius: 20; -fx-border-color: #ddd; -fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;"); }
                if (countdownLabel != null) countdownLabel.setText("Đã kết thúc");
                if (countdown != null) countdown.stop();
            }
            case CANCELLED -> {
                auctionStatus = "FINISHED";
                secondsLeft = 0;
                if (statusBadge   != null) { statusBadge.setText("❌ Đã hủy"); statusBadge.setStyle("-fx-background-color: #ffeaea; -fx-text-fill: #e53935; -fx-padding: 5 14; -fx-background-radius: 20; -fx-border-color: #e53935; -fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;"); }
                if (countdownLabel != null) countdownLabel.setText("Đã hủy");
                if (countdown != null) countdown.stop();
            }
        }
        updateBidFormState();
        // Gọi loadBidHistory() DUY NHẤT một lần tại đây
        loadBidHistory();
    }

    public void setReadOnly(String role) { this.userRole = role; updateBidFormState(); }

    // ── REALTIME POLL ─────────────────────────────────────────────────────
    // Poll chạy mỗi 2 giây. Nó vừa cập nhật UI vừa trigger auto-bid khi cần.
    // Không có timer auto-bid riêng — tránh 2 thread tranh ServerClient.send() synchronized.

    @SuppressWarnings("unchecked")
    private void startRealtimePoll() {
        realtimePoll = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (currentAuction == null) return;
            new Thread(() -> {
                Response bResp = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", currentAuction.getId());
                if (!bResp.isSuccess()) return;

                @SuppressWarnings("unchecked")
                List<BidTransaction> bids = (List<BidTransaction>) bResp.getData();
                if (bids == null) return;

                int latestCount = bids.size();
                boolean hasBids = latestCount > 0;

                // Tìm leader + giá mới nhất
                BidTransaction topBid = hasBids
                        ? bids.stream().max(java.util.Comparator.comparingDouble(BidTransaction::getAmount)).orElse(null)
                        : null;
                double newPrice = topBid != null ? topBid.getAmount() : currentAuction.getCurrentHighestBid();
                String leaderId = topBid != null ? topBid.getBidderId() : null;

                // ── Autobid cross-machine: client tự thực hiện nếu bị outbid ──
                if (autoBidActive && autoBidMax > 0 && "RUNNING".equals(auctionStatus)
                        && currentBidder != null
                        && leaderId != null
                        && !leaderId.equals(currentBidder.getId())
                        && newPrice > lastAutoBidPlaced) { // chỉ fire khi có bid MỚI hơn lần mình vừa đặt
                    double nextBid = newPrice + autoBidIncrement;
                    if (nextBid <= autoBidMax) {
                        lastAutoBidPlaced = nextBid; // đánh dấu ngay để tránh fire lại trong poll tiếp
                        final double bid = nextBid;
                        try { Thread.sleep(2000); } catch (InterruptedException ignored) {} // delay 2 giây tránh trùng với người khác
                        Response bidResp = ServerClient.getInstance().send(
                                "DO_PLACE_BID", currentAuction.getId(), currentBidder.getId(), bid);
                        if (!bidResp.isSuccess()) {
                            lastAutoBidPlaced = 0; // reset nếu thất bại
                            Platform.runLater(() -> {
                                autoBidActive = false;
                                setAutoBidStatus("🛑 Auto-Bid dừng: " + bidResp.getMessage(), false);
                            });
                        }
                        return;
                    } else {
                        Platform.runLater(() -> {
                            autoBidActive = false;
                            setAutoBidStatus("🛑 Auto-Bid dừng: đã đạt giá tối đa.", false);
                        });
                        ServerClient.getInstance().send("CANCEL_AUTO_BID",
                                currentAuction.getId(), currentBidder.getId());
                    }
                }

                // Chỉ update UI khi có thay đổi thực sự
                if (latestCount == bidCount && hasBids) return;
                if (!hasBids) return;

                // Sync currentAuction
                currentAuction.setCurrentHighestBid(newPrice);
                currentAuction.setCurrentLeaderId(leaderId);
                currentAuction.getBidHistory().clear();
                currentAuction.getBidHistory().addAll(bids);
                currentPrice = (long) newPrice;

                final long displayPrice = (long) newPrice;
                Platform.runLater(() -> {
                    currentPriceLabel.setText(formatPrice(displayPrice));
                    currentPriceLabel.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #e53935;");
                    loadBidHistory();
                });
            }, "bid-poll").start();
        }));
        realtimePoll.setCycleCount(Timeline.INDEFINITE);
        realtimePoll.play();
    }


    // ── FORM STATE ────────────────────────────────────────────────────────

    private void updateBidFormState() {
        boolean canBid = "BIDDER".equals(userRole) && "RUNNING".equals(auctionStatus);
        if (bidField         != null) bidField.setDisable(!canBid);
        if (bidButton        != null) bidButton.setDisable(!canBid);
        if (autoBidMaxField  != null) autoBidMaxField.setDisable(!canBid);
        if (autoBidIncrField != null) autoBidIncrField.setDisable(!canBid);
        if (bidErrorLabel != null) {
            if (!canBid) {
                if (!"BIDDER".equals(userRole)) {
                    bidErrorLabel.setText("⛔ Chỉ Bidder mới được đặt giá.");
                } else if ("UPCOMING".equals(auctionStatus)) {
                    bidErrorLabel.setText("⏳ Phiên chưa bắt đầu.");
                } else {
                    bidErrorLabel.setText("⛔ Phiên đã kết thúc.");
                }
            } else {
                bidErrorLabel.setText("");
            }
            bidErrorLabel.setStyle("-fx-text-fill: #e53935; -fx-font-size: 12;");
        }
    }

    // ── TABLE ─────────────────────────────────────────────────────────────

    private void setupTable() {
        bidderCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        priceCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        timeCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[2]));
        bidHistoryTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(String[] item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else {
                    // Highlight dòng có 🏆 (người dẫn đầu)
                    setStyle(item[0].contains("🏆") ? "-fx-background-color: #fff8e6;" : "");
                }
            }
        });
    }

    /**
     * Load lịch sử đấu giá từ currentAuction.getBidHistory().
     * Mỗi bid được thêm 1 lần duy nhất — không double.
     * Chart dùng "Lần N" làm nhãn X để tránh trùng timestamp gây đường thẳng đứng.
     */
    private void loadBidHistory() {
        bidHistoryTable.getItems().clear();
        priceSeries.getData().clear();
        bidCount = 0;

        if (currentAuction == null || currentAuction.getBidHistory().isEmpty()) {
            updateBidCount();
            return;
        }

        // Snapshot + sort theo thời gian tăng dần để biểu đồ đúng thứ tự
        List<BidTransaction> history = currentAuction.getBidHistory().stream()
                .filter(b -> b.getBidTime() != null)
                .sorted(java.util.Comparator.comparing(BidTransaction::getBidTime))
                .collect(java.util.stream.Collectors.toList());

        // Fetch user list trên background thread để không block UI
        new Thread(() -> {
            Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
            @SuppressWarnings("unchecked")
            List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();
            Platform.runLater(() -> renderBidHistory(history, allUsers));
        }, "load-bid-history").start();
    }

    @SuppressWarnings("unchecked")
    private void renderBidHistory(List<BidTransaction> history, List<User> allUsers) {
        bidHistoryTable.getItems().clear();
        priceSeries.getData().clear();
        bidCount = 0;

        // Thêm điểm khởi điểm vào chart (giá ban đầu trước bid đầu tiên)
        // để đường kẻ không bị đứng thẳng khi chỉ có 1 bid
        if (!history.isEmpty()) {
            // Điểm 0: giá khởi điểm auction (trước bid đầu tiên)
            // Dùng "Bắt đầu" làm label để phân biệt
            double startingPrice = history.get(0).getAmount(); // sẽ được ghi đè nếu có giá gốc
            // Lấy giá khởi điểm từ item nếu có, tạm dùng bid đầu tiên * 0.9 nếu không
            priceSeries.getData().add(new XYChart.Data<>("Bắt đầu",
                    (long)(startingPrice * 0.9 < startingPrice ? startingPrice * 0.9 : startingPrice - 1)));
        }

        // Tìm amount cao nhất trong toàn bộ lịch sử — chỉ bid đó mới hiện 🏆
        double maxAmount = history.stream().mapToDouble(BidTransaction::getAmount).max().orElse(-1);

        for (int i = 0; i < history.size(); i++) {
            BidTransaction tx = history.get(i);

            // Tên người đặt
            String bidderName = tx.getBidderId();
            for (User u : allUsers) {
                if (u.getId().equals(tx.getBidderId())) { bidderName = u.getFullName(); break; }
            }
            boolean isLeader = tx.getAmount() == maxAmount;
            String label = bidderName + (isLeader ? " 🏆" : "");
            String timeStr = tx.getBidTime() != null ? tx.getBidTime().format(TIME_FMT) : "—";

            // Thêm vào đầu bảng — bid mới nhất hiển thị trên cùng
            bidHistoryTable.getItems().add(0, new String[]{ label, formatPrice((long) tx.getAmount()), timeStr });
            bidCount++;

            // Thêm vào chart với nhãn X = "Lần N" (unique, tránh trùng timestamp)
            String chartLabel = "Lần " + (i + 1);
            if (priceSeries.getData().size() >= 20) priceSeries.getData().remove(0);
            priceSeries.getData().add(new XYChart.Data<>(chartLabel, (long) tx.getAmount()));
        }

        updateBidCount();
    }

    // ── CHART ─────────────────────────────────────────────────────────────

    private void setupChart() {
        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá đấu");
        bidChart.getData().add(priceSeries);
        bidChart.setLegendVisible(false);
        bidChart.setCreateSymbols(true);
        bidChart.setAnimated(false);
        yAxis.setForceZeroInRange(false);
        Platform.runLater(() -> {
            bidChart.lookupAll(".chart-series-line").forEach(n ->
                    n.setStyle("-fx-stroke: #e53935; -fx-stroke-width: 2.5px;"));
            bidChart.lookupAll(".chart-line-symbol").forEach(n ->
                    n.setStyle("-fx-background-color: #e53935, white; -fx-background-insets: 0, 2; -fx-background-radius: 6px; -fx-padding: 5px;"));
        });
    }

    // ── COUNTDOWN ─────────────────────────────────────────────────────────

    private void startCountdown() {
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (!"RUNNING".equals(auctionStatus)) return; // không đếm khi chưa/đã xong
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
        // Fetch lại toàn bộ bid mới nhất từ server để đảm bảo winner + giá chính xác
        Response freshBids = ServerClient.getInstance().send("GET_BIDS_BY_AUCTION", currentAuction.getId());
        if (freshBids.isSuccess()) {
            List<BidTransaction> bids = (List<BidTransaction>) freshBids.getData();
            if (!bids.isEmpty()) {
                BidTransaction latestBid = bids.stream()
                        .max(java.util.Comparator.comparingDouble(BidTransaction::getAmount))
                        .orElse(bids.get(bids.size() - 1));
                // Sync giá + leader chính xác nhất vào currentAuction
                currentAuction.setCurrentHighestBid(latestBid.getAmount());
                currentAuction.setCurrentLeaderId(latestBid.getBidderId());
                currentAuction.getBidHistory().clear();
                currentAuction.getBidHistory().addAll(bids);
            }
        }

        Response iResp = ServerClient.getInstance().send("GET_ALL_ITEMS");
        List<Item> allItems = iResp.isSuccess() ? (List<Item>) iResp.getData() : List.of();
        Item auctionItem = allItems.stream()
                .filter(i -> i.getId().equals(currentAuction.getItemId()))
                .findFirst().orElse(null);

        Response uResp = ServerClient.getInstance().send("GET_ALL_USERS");
        List<User> allUsers = uResp.isSuccess() ? (List<User>) uResp.getData() : List.of();

        Seller auctionSeller = allUsers.stream()
                .filter(u -> u.getId().equals(currentAuction.getSellerId()) && u instanceof Seller)
                .map(u -> (Seller) u).findFirst().orElse(null);

        currentAuction.finish(auctionItem, auctionSeller);
        ServerClient.getInstance().send("UPDATE_AUCTION", currentAuction);

        // Đánh dấu winner trong bảng bids
        String winnerId = currentAuction.getCurrentLeaderId();
        if (winnerId != null) {
            ServerClient.getInstance().send("MARK_WON", currentAuction.getId(), winnerId);
        }

        boolean isWinner = currentBidder != null && currentBidder.getId().equals(winnerId);

        Platform.runLater(() -> {
            if (winnerId != null) {
                String winnerName = winnerId;
                for (User u : allUsers)
                    if (u.getId().equals(winnerId)) { winnerName = u.getFullName(); break; }
                showStyledAlert(
                        Alert.AlertType.INFORMATION,
                        isWinner ? "🏆 Chúc mừng!" : "Phiên đã kết thúc",
                        isWinner ? "Bạn đã thắng!" : "Người thắng: " + winnerName,
                        isWinner
                                ? "🎉 Chúc mừng " + (currentBidder != null ? currentBidder.getFullName() : "") + "!\n\n"
                                + "Sản phẩm: " + productName.getText() + "\n"
                                + "Giá thắng: " + formatPrice((long) currentAuction.getCurrentHighestBid())
                                : "Người thắng: " + winnerName + "\n"
                                + "Giá thắng: " + formatPrice((long) currentAuction.getCurrentHighestBid()));
            } else {
                showStyledAlert(Alert.AlertType.INFORMATION,
                        "Phiên đã kết thúc", "Không có người đặt giá",
                        "Phiên đấu giá kết thúc mà không có ai đặt giá.");
            }
        });
    }

    // ── BACK ──────────────────────────────────────────────────────────────

    private void setupBackButton() {
        backButton.setOnAction(event -> {
            // Dừng tất cả timer/poll của màn hình này trước khi chuyển scene
            if (countdown    != null) { countdown.stop();    countdown    = null; }
            if (realtimePoll != null) { realtimePoll.stop(); realtimePoll = null; }
            autoBidActive = false;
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

    // ── ĐẶT GIÁ ──────────────────────────────────────────────────────────

    @FXML
    private void handleBid() {
        if (!"BIDDER".equals(userRole))   { showError("⛔ Chỉ Bidder mới được đặt giá!"); return; }
        if (!"RUNNING".equals(auctionStatus)) { showError("⛔ Phiên đã kết thúc!"); return; }
        String input = bidField.getText().trim();
        if (input.isEmpty()) { showError("⚠️ Vui lòng nhập giá!"); return; }

        try {
            long bidAmount = Long.parseLong(input.replaceAll("[^0-9]", ""));
            if (bidAmount <= currentPrice) { showError("⚠️ Giá phải cao hơn " + formatPrice(currentPrice) + "!"); return; }
            if (currentBidder != null && currentBidder.getBalance() < bidAmount) {
                showError("⚠️ Số dư không đủ! Hiện có: " + formatPrice((long) currentBidder.getBalance())); return;
            }

            // Disable nút tránh double-click trong lúc chờ server
            if (bidButton != null) bidButton.setDisable(true);
            if (bidErrorLabel != null) {
                bidErrorLabel.setText("⏳ Đang xử lý...");
                bidErrorLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 11;");
            }

            final String bidderId = currentBidder != null ? currentBidder.getId() : "guest";
            final long finalBidAmount = bidAmount;

            // Chạy network calls trên background thread — không block UI
            new Thread(() -> {
                boolean accepted = false;
                if (currentAuction != null) {
                    // Dùng DO_PLACE_BID thay vì placeBid() local.
                    // placeBid() local chỉ chạy trên bản copy ở client → server RAM không được update
                    // → khi client khác (linh) auto-bid, server dùng currentHighestBid cũ → từ chối.
                    Response bidResp = ServerClient.getInstance().send(
                            "DO_PLACE_BID", currentAuction.getId(), bidderId, (double) finalBidAmount);
                    accepted = bidResp.isSuccess();
                    if (accepted) {
                        // Sync lại object local để UI hiển thị đúng
                        currentAuction.setCurrentHighestBid(finalBidAmount);
                        currentAuction.setCurrentLeaderId(bidderId);
                        if (currentBidder != null) {
                            // Lấy balance mới từ server (server đã trừ tiền qua placeBid)
                            Response balResp = ServerClient.getInstance().send("GET_USER_BALANCE", bidderId);
                            if (balResp.isSuccess() && balResp.getData() instanceof Double freshBal) {
                                currentBidder.setBalance(freshBal);
                            }
                        }
                    }
                } else {
                    accepted = true;
                }

                final boolean finalAccepted = accepted;
                Platform.runLater(() -> {
                    // Re-enable nút sau khi xong
                    if (bidButton != null) bidButton.setDisable(!"RUNNING".equals(auctionStatus));

                    if (!finalAccepted) { showError("⚠️ Đặt giá thất bại! Kiểm tra quy tắc hoặc số dư."); return; }

                    currentPrice = finalBidAmount;
                    currentPriceLabel.setText(formatPrice(currentPrice));
                    currentPriceLabel.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #2e7d32;");
                    new Timeline(new KeyFrame(Duration.seconds(1.5), ev ->
                            currentPriceLabel.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #e67e00;")
                    )).play();

                    loadBidHistory();        // reload 1 lần duy nhất
                    bidField.clear();
                    if (bidErrorLabel != null) {
                        bidErrorLabel.setText("✅ Đặt giá thành công! Bạn đang dẫn đầu.");
                        bidErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");
                    }
                });
            }, "place-bid").start();

        } catch (NumberFormatException e) { showError("⚠️ Giá không hợp lệ! Chỉ nhập số."); }
    }

    // ── AUTO-BID ──────────────────────────────────────────────────────────

    @FXML
    private void handleEnableAutoBid() {
        if (!"BIDDER".equals(userRole))  { setAutoBidStatus("⛔ Chỉ Bidder mới dùng được.", false); return; }
        if (!"RUNNING".equals(auctionStatus)) { setAutoBidStatus("⛔ Phiên chưa/đã kết thúc.", false); return; }
        if (currentAuction == null || currentBidder == null) { setAutoBidStatus("⛔ Chưa sẵn sàng.", false); return; }
        if (autoBidMaxField == null || autoBidIncrField == null) return;

        String maxStr  = autoBidMaxField.getText().trim();
        String incrStr = autoBidIncrField.getText().trim();
        if (maxStr.isEmpty() || incrStr.isEmpty()) {
            setAutoBidStatus("⚠️ Điền đủ Giá tối đa và Bước giá.", false); return;
        }
        try {
            double maxBid    = Double.parseDouble(maxStr.replaceAll("[^0-9.]", ""));
            double increment = Double.parseDouble(incrStr.replaceAll("[^0-9.]", ""));
            if (maxBid <= currentPrice)  { setAutoBidStatus("⚠️ Giá tối đa phải > giá hiện tại.", false); return; }
            if (increment <= 0)          { setAutoBidStatus("⚠️ Bước giá phải > 0.", false); return; }

            setAutoBidStatus("⏳ Đang đăng ký...", true);

            final double fMax = maxBid, fIncr = increment;
            new Thread(() -> {
                // Lưu config lên DB (cross-machine) VÀ RAM server (local)
                Response resp = ServerClient.getInstance().send(
                        "REGISTER_AUTO_BID",
                        currentAuction.getId(), currentBidder.getId(), fMax, fIncr);
                Platform.runLater(() -> {
                    if (resp.isSuccess()) {
                        // Lưu config local để client tự thực hiện autobid qua poll
                        autoBidMax       = fMax;
                        lastAutoBidPlaced = 0; // reset khi bật mới
                        autoBidIncrement = fIncr;
                        autoBidActive    = true;
                        setAutoBidStatus("✅ Auto-Bid bật!\n   Max: " + formatPrice((long) fMax)
                                + " | Bước: " + formatPrice((long) fIncr), true);
                    } else {
                        setAutoBidStatus("❌ Đăng ký thất bại: " + resp.getMessage(), false);
                    }
                });
            }, "register-autobid").start();

        } catch (NumberFormatException e) {
            setAutoBidStatus("⚠️ Nhập số hợp lệ.", false);
        }
    }

    @FXML
    private void handleCancelAutoBid() {
        if (currentAuction == null || currentBidder == null) return;
        new Thread(() -> {
            ServerClient.getInstance().send(
                    "CANCEL_AUTO_BID", currentAuction.getId(), currentBidder.getId());
            Platform.runLater(() -> {
                autoBidActive    = false;
                autoBidMax       = 0;
                autoBidIncrement = 0;
                lastAutoBidPlaced = 0;
                autoBidIncrement = 0;
                setAutoBidStatus("🛑 Auto-Bid đã tắt.", false);
            });
        }, "cancel-autobid").start();
    }

    private void setAutoBidStatus(String msg, boolean ok) {
        if (autoBidStatusLabel != null) {
            autoBidStatusLabel.setText(msg);
            autoBidStatusLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + (ok ? "#2e7d32;" : "#e53935;"));
        }
    }

    // ── HELPERS ───────────────────────────────────────────────────────────

    private void showError(String msg) {
        if (bidErrorLabel != null) {
            bidErrorLabel.setText(msg);
            bidErrorLabel.setStyle("-fx-text-fill: #e53935; -fx-font-size: 11;");
        }
    }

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

    /** Style chung cho badge trạng thái */
    private String badgeStyle(String color) {
        return "-fx-background-color: rgba(" + hexToRgb(color) + ",0.15); -fx-text-fill: " + color + ";" +
                "-fx-padding: 5 14; -fx-background-radius: 20;" +
                "-fx-border-color: " + color + "; -fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;";
    }

    private String hexToRgb(String hex) {
        // Đơn giản: map 2 màu dùng trong app
        return switch (hex) {
            case "#4ade80" -> "74,222,128";
            case "#60a5fa" -> "96,165,250";
            default -> "200,200,200";
        };
    }

    private String formatPrice(long price) { return String.format("%,d đ", price); }
}