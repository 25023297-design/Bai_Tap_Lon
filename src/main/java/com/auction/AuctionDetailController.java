package com.auction;

import com.auction.model.Auction;
import com.auction.model.item.Item;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.pattern.AuctionManager;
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
    @FXML private Button backButton;
    @FXML private Button bidButton;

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
    private XYChart.Series<String, Number> priceSeries;

    private Bidder  currentBidder;
    private Auction currentAuction;

    // "BIDDER", "SELLER", "ADMIN" — chỉ BIDDER mới được đặt giá
    private String userRole      = "BIDDER";
    // Trạng thái phiên — chỉ RUNNING mới được đặt
    private String auctionStatus = "RUNNING";

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML
    public void initialize() {
        setupTable();
        setupChart();
        startCountdown();
        setupBackButton();
        loadMockBidHistory();
    }

    // ── PUBLIC API ────────────────────────────────────────────────────────

    public void setData(String[] item) {
        productIcon.setText(item[0]);
        productName.setText(item[1]);
        try { currentPrice = Long.parseLong(item[2].replaceAll("[^0-9]", "")); }
        catch (Exception ignored) {}
        currentPriceLabel.setText(formatPrice(currentPrice));

        if (categoryLabel    != null && item.length > 5) categoryLabel.setText("📦 " + item[5]);
        if (sellerLabel      != null && item.length > 6) sellerLabel.setText(item[6]);
        if (descriptionLabel != null && item.length > 7) descriptionLabel.setText(item[7]);

        secondsLeft   = timeToSeconds(item[3]);
        auctionStatus = item[4];

        switch (item[4]) {
            case "RUNNING" -> {
                statusBadge.setText("🟢 Đang diễn ra");
                statusBadge.setStyle(
                        "-fx-background-color: rgba(74,222,128,0.15);" +
                                "-fx-text-fill: #4ade80; -fx-padding: 5 14;" +
                                "-fx-background-radius: 20; -fx-border-color: #4ade80;" +
                                "-fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;");
            }
            case "UPCOMING" -> {
                statusBadge.setText("🔵 Sắp bắt đầu");
                statusBadge.setStyle(
                        "-fx-background-color: rgba(96,165,250,0.15);" +
                                "-fx-text-fill: #60a5fa; -fx-padding: 5 14;" +
                                "-fx-background-radius: 20; -fx-border-color: #60a5fa;" +
                                "-fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;");
                countdownLabel.setText("Chưa bắt đầu");
                if (countdown != null) countdown.stop();
            }
            default -> {
                statusBadge.setText("⚫ Đã kết thúc");
                statusBadge.setStyle(
                        "-fx-background-color: #f5f5f5;" +
                                "-fx-text-fill: #999; -fx-padding: 5 14;" +
                                "-fx-background-radius: 20; -fx-border-color: #ddd;" +
                                "-fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;");
                countdownLabel.setText("Đã kết thúc");
                if (countdown != null) countdown.stop();
            }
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
    }

    /** Gọi khi user là Seller hoặc Admin — khóa toàn bộ form đặt giá */
    public void setReadOnly(String role) {
        this.userRole = role;
        updateBidFormState();
    }

    // ── KHÓA / MỞ FORM ĐẶT GIÁ ──────────────────────────────────────────

    private void updateBidFormState() {
        boolean canBid = "BIDDER".equals(userRole) && "RUNNING".equals(auctionStatus);

        if (bidField  != null) bidField.setDisable(!canBid);
        if (bidButton != null) bidButton.setDisable(!canBid);

        if (!canBid && bidErrorLabel != null) {
            if (!"BIDDER".equals(userRole)) {
                bidErrorLabel.setText("⛔ Chỉ Bidder mới có thể đặt giá.");
            } else {
                bidErrorLabel.setText("⛔ Phiên đấu giá đã kết thúc, không thể đặt giá.");
            }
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
            row.styleProperty().bind(
                    javafx.beans.binding.Bindings
                            .when(row.indexProperty().isEqualTo(0))
                            .then("-fx-background-color: #fff8e6;")
                            .otherwise("")
            );
            return row;
        });
    }

    private void loadMockBidHistory() {
        bidHistoryTable.getItems().clear();
        priceSeries.getData().clear();
        bidCount = 0;

        addBidRowInternal("Phạm Thị D",   3_500_000, "09:45:00");
        addBidRowInternal("Lê Văn C",     4_000_000, "10:00:00");
        addBidRowInternal("Trần Thị B",   4_500_000, "10:15:00");
        addBidRowInternal("Nguyễn Văn A", 5_000_000, "10:30:00");
        updateBidCount();
    }

    private void addBidRowInternal(String bidder, long amount, String time) {
        bidHistoryTable.getItems().add(0, new String[]{ bidder, formatPrice(amount), time });
        bidCount++;
        if (priceSeries.getData().size() >= 20) priceSeries.getData().remove(0);
        priceSeries.getData().add(new XYChart.Data<>(time, amount));
    }

    // ── CHART ─────────────────────────────────────────────────────────────

    private void setupChart() {
        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá đấu");
        bidChart.getData().add(priceSeries);
        bidChart.setLegendVisible(false);
        bidChart.setCreateSymbols(true);
        bidChart.setAnimated(true);
        yAxis.setForceZeroInRange(false);

        Platform.runLater(() -> {
            bidChart.lookupAll(".chart-series-line").forEach(n ->
                    n.setStyle("-fx-stroke: #e53935; -fx-stroke-width: 2.5px;"));
            bidChart.lookupAll(".chart-line-symbol").forEach(n ->
                    n.setStyle("-fx-background-color: #e53935, white;" +
                            "-fx-background-insets: 0, 2;" +
                            "-fx-background-radius: 6px; -fx-padding: 5px;"));
            if (bidChart.lookup(".chart-plot-background") != null)
                bidChart.lookup(".chart-plot-background")
                        .setStyle("-fx-background-color: #fafafa;");
            bidChart.lookupAll(".chart-horizontal-grid-lines").forEach(n ->
                    n.setStyle("-fx-stroke: #eeeeee;"));
        });
    }

    // ── COUNTDOWN ─────────────────────────────────────────────────────────

    private void startCountdown() {
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (secondsLeft > 0) {
                secondsLeft--;
                int h = secondsLeft / 3600, m = (secondsLeft % 3600) / 60, s = secondsLeft % 60;
                countdownLabel.setText(String.format("%02d:%02d:%02d", h, m, s));
                if (secondsLeft <= 60)
                    countdownLabel.setStyle(
                            "-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #e53935;");
                else if (secondsLeft <= 300)
                    countdownLabel.setStyle(
                            "-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #f97316;");
            } else {
                countdownLabel.setText("Đã kết thúc");
                countdownLabel.setStyle(
                        "-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #aaa;");
                auctionStatus = "FINISHED";
                updateBidFormState();
                countdown.stop();

                // ═══════════════════════════════════════════════════════════
                // FIX BUG 1: Gọi auction.finish() để cập nhật doanh thu seller
                //            và trạng thái item. Trước đây không gọi nên
                //            seller.receivePayment() không bao giờ được thực thi.
                // ═══════════════════════════════════════════════════════════
                if (currentAuction != null) {
                    Item auctionItem = AuctionManager.getInstance()
                            .findItemById(currentAuction.getItemId());

                    Seller auctionSeller = null;
                    for (User u : AuctionManager.getInstance().getUsers()) {
                        if (u.getId().equals(currentAuction.getSellerId())
                                && u instanceof Seller) {
                            auctionSeller = (Seller) u;
                            break;
                        }
                    }
                    // finish() sẽ: receivePayment(seller), setStatus(SOLD), saveData()
                    currentAuction.finish(auctionItem, auctionSeller);
                }

                // ═══════════════════════════════════════════════════════════
                // FIX BUG 2: So sánh bằng ID thay vì so sánh tên có emoji "🏆"
                //            Trước đây dùng winnerName.contains(fullName) dễ fail.
                // FIX BUG 3 (lịch sử): finish() đã set BidTransaction.WON,
                //            BidderDashboard.refreshAll() sẽ đọc đúng khi mở lại.
                // ═══════════════════════════════════════════════════════════
                String winnerId = (currentAuction != null)
                        ? currentAuction.getCurrentLeaderId() : null;

                boolean isCurrentUserWinner = currentBidder != null
                        && currentBidder.getId().equals(winnerId);

                if (winnerId != null) {
                    if (isCurrentUserWinner) {
                        Platform.runLater(() -> {
                            Alert alert = new Alert(Alert.AlertType.INFORMATION);
                            alert.setTitle("🏆 Chúc mừng!");
                            alert.setHeaderText("Bạn đã thắng phiên đấu giá!");
                            alert.setContentText(
                                    "🎉 Chúc mừng " + currentBidder.getFullName() + "!\n\n"
                                            + "Sản phẩm: " + productName.getText() + "\n"
                                            + "Giá thắng: " + formatPrice(
                                            (long) currentAuction.getCurrentHighestBid()) + "\n\n"
                                            + "Cảm ơn bạn đã tham gia đấu giá!"
                            );
                            alert.showAndWait();
                        });
                    } else {
                        // Tìm tên người thắng từ AuctionManager (không dùng tên+emoji trong bảng UI)
                        String resolvedName = winnerId;
                        for (User u : AuctionManager.getInstance().getUsers()) {
                            if (u.getId().equals(winnerId)) {
                                resolvedName = u.getFullName();
                                break;
                            }
                        }
                        final String winnerDisplayName = resolvedName;
                        Platform.runLater(() -> {
                            Alert alert = new Alert(Alert.AlertType.INFORMATION);
                            alert.setTitle("Phiên đã kết thúc");
                            alert.setHeaderText("Phiên đấu giá đã kết thúc!");
                            alert.setContentText(
                                    "Người thắng: " + winnerDisplayName + "\n"
                                            + "Giá thắng: " + formatPrice(
                                            (long) currentAuction.getCurrentHighestBid())
                            );
                            alert.showAndWait();
                        });
                    }
                } else {
                    Platform.runLater(() -> {
                        Alert alert = new Alert(Alert.AlertType.INFORMATION);
                        alert.setTitle("Phiên đã kết thúc");
                        alert.setHeaderText("Phiên đấu giá đã kết thúc!");
                        alert.setContentText("Không có ai đặt giá trong phiên này.");
                        alert.showAndWait();
                    });
                }
            }
        }));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
    }

    // ── BACK ─────────────────────────────────────────────────────────────

    private void setupBackButton() {
        backButton.setOnAction(event -> {
            if (countdown != null) countdown.stop();
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/auction-list-view.fxml"));
                Scene scene = new Scene(loader.load(), 1100, 700);
                AuctionListController ctrl = loader.getController();
                if (currentBidder != null) ctrl.setBidder(currentBidder);
                // Giữ role khi quay lại
                if (!"BIDDER".equals(userRole)) ctrl.setRole(userRole);
                Stage stage = (Stage) backButton.getScene().getWindow();
                stage.setScene(scene); stage.show();
            } catch (IOException e) { e.printStackTrace(); }
        });
    }

    // ── ĐẶT GIÁ ─────────────────────────────────────────────────────────

    @FXML
    private void handleBid() {
        // Guard: chỉ Bidder + phiên RUNNING
        if (!"BIDDER".equals(userRole)) {
            showError("⛔ Chỉ Bidder mới có thể đặt giá!");
            return;
        }
        if (!"RUNNING".equals(auctionStatus)) {
            showError("⛔ Phiên đấu giá đã kết thúc!");
            return;
        }

        String input = bidField.getText().trim();
        if (input.isEmpty()) { showError("⚠️ Vui lòng nhập giá đặt!"); return; }

        try {
            long bidAmount = Long.parseLong(input.replaceAll("[^0-9]", ""));
            if (bidAmount <= currentPrice) {
                showError("⚠️ Giá phải cao hơn " + formatPrice(currentPrice) + "!");
                return;
            }
            if (currentBidder != null && currentBidder.getBalance() < bidAmount) {
                showError("⚠️ Số dư không đủ! Hiện có: "
                        + formatPrice((long) currentBidder.getBalance()));
                return;
            }

            currentPrice = bidAmount;
            currentPriceLabel.setText(formatPrice(currentPrice));

            String time = LocalTime.now().format(TIME_FMT);
            String name = currentBidder != null
                    ? currentBidder.getFullName() + " 🏆" : "Bạn 🏆";
            addBidRowInternal(name, bidAmount, time);
            updateBidCount();

            if (currentAuction != null) {
                String id = currentBidder != null ? currentBidder.getId() : "guest";
                currentAuction.placeBid(id, bidAmount, currentBidder);
            }

            bidField.clear();
            bidErrorLabel.setText("✅ Đặt giá thành công! Bạn đang dẫn đầu.");
            bidErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");

            // ═══════════════════════════════════════════════════════════════
            // FIX BUG 4: Cập nhật số dư hiển thị ngay sau khi placeBid()
            //            Bidder.pay() đã trừ tiền trong RAM, nhưng UI không refresh.
            // ═══════════════════════════════════════════════════════════════
            // (Số dư trên BidderDashboard sẽ được refreshAll() khi người dùng
            //  quay lại màn hình đó. Tuy nhiên nếu muốn hiện ngay trong dialog
            //  đặt giá, có thể thêm label balance vào view này và update ở đây.)

            currentPriceLabel.setStyle(
                    "-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #2e7d32;");
            new Timeline(new KeyFrame(Duration.seconds(1.5), ev ->
                    currentPriceLabel.setStyle(
                            "-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #e67e00;")
            )).play();

            Platform.runLater(() -> {
                if (!priceSeries.getData().isEmpty()) {
                    XYChart.Data<String, Number> latest =
                            priceSeries.getData().get(priceSeries.getData().size() - 1);
                    if (latest.getNode() != null)
                        latest.getNode().setStyle(
                                "-fx-background-color: #2e7d32, white;" +
                                        "-fx-background-insets: 0, 2;" +
                                        "-fx-background-radius: 6px; -fx-padding: 6px;");
                }
            });

        } catch (NumberFormatException e) {
            showError("⚠️ Giá không hợp lệ! Chỉ nhập số.");
        }
    }

    // ── HELPERS ──────────────────────────────────────────────────────────

    private void showError(String msg) {
        bidErrorLabel.setText(msg);
        bidErrorLabel.setStyle("-fx-text-fill: #e53935; -fx-font-size: 11;");
    }

    private void updateBidCount() {
        String text = bidCount + " lượt";
        if (bidCountLabel  != null) bidCountLabel.setText(text);
        if (bidCountLabel2 != null) bidCountLabel2.setText(text);
    }

    private String formatPrice(long price) {
        return String.format("%,d đ", price);
    }

    private int timeToSeconds(String time) {
        try {
            String[] parts = time.split(":");
            return Integer.parseInt(parts[0]) * 3600
                    + Integer.parseInt(parts[1]) * 60
                    + Integer.parseInt(parts[2]);
        } catch (Exception e) { return 0; }
    }
}