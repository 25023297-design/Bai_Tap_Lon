package com.auction;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.CategoryAxis;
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
    @FXML private Label startPriceLabel;
    @FXML private Label endTimeLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label bidCountLabel;
    @FXML private TextField bidField;
    @FXML private Button backButton;

    @FXML private TableView<String[]> bidHistoryTable;
    @FXML private TableColumn<String[], String> bidderCol;
    @FXML private TableColumn<String[], String> priceCol;
    @FXML private TableColumn<String[], String> timeCol;

    @FXML private LineChart<String, Number> bidChart;
    @FXML private CategoryAxis xAxis;
    @FXML private NumberAxis yAxis;

    private long currentPrice = 5_000_000;
    private int secondsLeft   = 9000;
    private int bidCount      = 0;
    private Timeline countdown;
    private XYChart.Series<String, Number> priceSeries;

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

    public void setData(String[] item) {
        productIcon.setText(item[0]);
        productName.setText(item[1]);
        currentPriceLabel.setText(item[2]);

        if (categoryLabel != null && item.length > 5) categoryLabel.setText("📦 " + item[5]);
        if (sellerLabel   != null && item.length > 6) sellerLabel.setText("👤 Người bán: " + item[6]);
        if (descriptionLabel != null && item.length > 7) descriptionLabel.setText(item[7]);

        secondsLeft = timeToSeconds(item[3]);

        switch (item[4]) {
            case "RUNNING" -> {
                statusBadge.setText("🟢 Đang diễn ra");
                statusBadge.setStyle("-fx-background-color: rgba(74,222,128,0.15);" +
                        "-fx-text-fill: #4ade80; -fx-padding: 4 14;" +
                        "-fx-background-radius: 20; -fx-border-color: #4ade80;" +
                        "-fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;");
            }
            case "UPCOMING" -> {
                statusBadge.setText("🔵 Sắp bắt đầu");
                statusBadge.setStyle("-fx-background-color: rgba(96,165,250,0.15);" +
                        "-fx-text-fill: #60a5fa; -fx-padding: 4 14;" +
                        "-fx-background-radius: 20; -fx-border-color: #60a5fa;" +
                        "-fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;");
                countdownLabel.setText("Chưa bắt đầu");
                if (countdown != null) countdown.stop();
            }
            default -> {
                statusBadge.setText("⚫ Đã kết thúc");
                statusBadge.setStyle("-fx-background-color: #1e1e1e;" +
                        "-fx-text-fill: #666; -fx-padding: 4 14;" +
                        "-fx-background-radius: 20; -fx-border-color: #333;" +
                        "-fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;");
                countdownLabel.setText("Đã kết thúc");
                if (countdown != null) countdown.stop();
            }
        }
    }

    // ── TABLE ──────────────────────────────────────────────────────────

    private void setupTable() {
        bidderCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        priceCol.setCellValueFactory(d  -> new SimpleStringProperty(d.getValue()[1]));
        timeCol.setCellValueFactory(d   -> new SimpleStringProperty(d.getValue()[2]));

        bidHistoryTable.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-control-inner-background: #12122a;" +
                        "-fx-control-inner-background-alt: #0f0f22;" +
                        "-fx-text-fill: white;"
        );
    }

    private void loadMockBidHistory() {
        addBidRow("Nguyễn Văn A", 5_000_000, "10:30:00");
        addBidRow("Trần Thị B",   4_500_000, "10:15:00");
        addBidRow("Lê Văn C",     4_000_000, "10:00:00");
        addBidRow("Phạm Thị D",   3_500_000, "09:45:00");
        updateBidCount();
    }

    private void addBidRow(String bidder, long amount, String time) {
        bidHistoryTable.getItems().add(0, new String[]{
                bidder,
                String.format("%,d đ", amount),
                time
        });
        bidCount++;
        // Update chart
        priceSeries.getData().add(new XYChart.Data<>(time, amount));
    }

    // ── CHART ──────────────────────────────────────────────────────────

    private void setupChart() {
        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá đấu");
        bidChart.getData().add(priceSeries);

        // Dark theme styling
        bidChart.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-plot-background-color: #0d0d1a;" +
                        "-fx-horizontal-grid-lines-visible: true;" +
                        "-fx-vertical-grid-lines-visible: false;"
        );
        bidChart.setLegendVisible(false);
        bidChart.setCreateSymbols(true);
    }

    // ── COUNTDOWN ─────────────────────────────────────────────────────

    private void startCountdown() {
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (secondsLeft > 0) {
                secondsLeft--;
                int h = secondsLeft / 3600;
                int m = (secondsLeft % 3600) / 60;
                int s = secondsLeft % 60;
                countdownLabel.setText(String.format("%02d:%02d:%02d", h, m, s));

                // Flash red in last 60s
                if (secondsLeft <= 60) {
                    countdownLabel.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: #ef4444;");
                }
            } else {
                countdownLabel.setText("Đã kết thúc");
                countdownLabel.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #666;");
                countdown.stop();
            }
        }));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
    }

    // ── BACK ──────────────────────────────────────────────────────────

    private void setupBackButton() {
        backButton.setOnAction(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/auction-list-view.fxml"));
                Scene scene = new Scene(loader.load(), 1100, 700);
                Stage stage = (Stage) backButton.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    // ── BID ───────────────────────────────────────────────────────────

    @FXML
    private void handleBid() {
        String input = bidField.getText().trim();

        if (input.isEmpty()) {
            showError("⚠️ Vui lòng nhập giá đặt!");
            return;
        }
        try {
            long bidAmount = Long.parseLong(input.replaceAll("[^0-9]", ""));

            if (bidAmount <= currentPrice) {
                showError("⚠️ Giá đặt phải cao hơn " + String.format("%,d đ", currentPrice) + "!");
                return;
            }

            currentPrice = bidAmount;
            currentPriceLabel.setText(String.format("%,d đ", currentPrice));

            String time = LocalTime.now().format(TIME_FMT);
            addBidRow("Bạn", bidAmount, time);
            updateBidCount();

            bidField.clear();
            bidErrorLabel.setText("✅ Đặt giá thành công!");
            bidErrorLabel.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 11;");

        } catch (NumberFormatException e) {
            showError("⚠️ Giá không hợp lệ! Chỉ nhập số.");
        }
    }

    // ── HELPERS ───────────────────────────────────────────────────────

    private void showError(String msg) {
        bidErrorLabel.setText(msg);
        bidErrorLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 11;");
    }

    private void updateBidCount() {
        if (bidCountLabel != null)
            bidCountLabel.setText(bidHistoryTable.getItems().size() + " lần");
    }

    private int timeToSeconds(String time) {
        try {
            String[] parts = time.split(":");
            return Integer.parseInt(parts[0]) * 3600
                    + Integer.parseInt(parts[1]) * 60
                    + Integer.parseInt(parts[2]);
        } catch (Exception e) {
            return 0;
        }
    }
}