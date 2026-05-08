package com.auction;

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

    // ── FXML fields ──────────────────────────────────────────────────────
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
    @FXML private TextField bidField;
    @FXML private Button backButton;

    @FXML private TableView<String[]>          bidHistoryTable;
    @FXML private TableColumn<String[], String> bidderCol;
    @FXML private TableColumn<String[], String> priceCol;
    @FXML private TableColumn<String[], String> timeCol;

    @FXML private LineChart<String, Number> bidChart;
    @FXML private CategoryAxis              xAxis;
    @FXML private NumberAxis                yAxis;

    // ── State ────────────────────────────────────────────────────────────
    private long     currentPrice = 5_000_000;
    private int      secondsLeft  = 9_000;
    private int      bidCount     = 0;
    private Timeline countdown;
    private XYChart.Series<String, Number> priceSeries;

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    // ── Init ─────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTable();
        setupChart();
        startCountdown();
        setupBackButton();
        loadMockBidHistory();
    }

    /** Nhận dữ liệu từ AuctionListController */
    public void setData(String[] item) {
        productIcon.setText(item[0]);
        productName.setText(item[1]);

        // Parse giá từ chuỗi "5,000,000 đ" → long
        try {
            String raw = item[2].replaceAll("[^0-9]", "");
            currentPrice = Long.parseLong(raw);
        } catch (Exception ignored) {}
        currentPriceLabel.setText(formatPrice(currentPrice));

        if (categoryLabel  != null && item.length > 5) categoryLabel.setText("📦 " + item[5]);
        if (sellerLabel    != null && item.length > 6) sellerLabel.setText(item[6]);
        if (descriptionLabel != null && item.length > 7) descriptionLabel.setText(item[7]);

        secondsLeft = timeToSeconds(item[3]);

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
                        "-fx-background-color: #1e1e1e;" +
                                "-fx-text-fill: #666; -fx-padding: 5 14;" +
                                "-fx-background-radius: 20; -fx-border-color: #333;" +
                                "-fx-border-radius: 20; -fx-border-width: 1; -fx-font-size: 12;");
                countdownLabel.setText("Đã kết thúc");
                if (countdown != null) countdown.stop();
            }
        }
    }

    // ── TABLE ────────────────────────────────────────────────────────────

    private void setupTable() {
        bidderCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        priceCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        timeCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[2]));

        // Style từng hàng
        bidHistoryTable.setRowFactory(tv -> {
            TableRow<String[]> row = new TableRow<>();
            row.styleProperty().bind(
                    javafx.beans.binding.Bindings.when(row.indexProperty().isEqualTo(0))
                            .then("-fx-background-color: rgba(240,165,0,0.12);") // hàng đầu = cao nhất
                            .otherwise("")
            );
            return row;
        });
    }

    private void loadMockBidHistory() {
        // Xoá dữ liệu cũ trước khi thêm mock
        bidHistoryTable.getItems().clear();
        priceSeries.getData().clear();
        bidCount = 0;

        addBidRow("Nguyễn Văn A", 5_500_000, "10:30:00");
        addBidRow("Trần Thị B",   5_000_000, "10:15:00");
        addBidRow("Lê Văn C",     4_500_000, "10:00:00");
        addBidRow("Phạm Thị D",   4_000_000, "09:45:00");
        updateBidCount();
    }

    /** Thêm 1 dòng vào bảng VÀ cập nhật chart */
    private void addBidRow(String bidder, long amount, String time) {
        // Thêm vào đầu bảng (mới nhất lên trên)
        bidHistoryTable.getItems().add(0, new String[]{
                bidder,
                formatPrice(amount),
                time
        });
        bidCount++;

        // Thêm điểm vào LiveChart — giữ tối đa 20 điểm để chart không quá chật
        if (priceSeries.getData().size() >= 20) {
            priceSeries.getData().remove(0);
        }
        priceSeries.getData().add(new XYChart.Data<>(time, amount));

        // Style điểm mới nhất màu vàng
        Platform.runLater(() -> {
            if (!priceSeries.getData().isEmpty()) {
                XYChart.Data<String, Number> latest =
                        priceSeries.getData().get(priceSeries.getData().size() - 1);
                if (latest.getNode() != null) {
                    latest.getNode().setStyle(
                            "-fx-background-color: #f0a500, white;" +
                                    "-fx-background-insets: 0, 2;" +
                                    "-fx-background-radius: 6px;" +
                                    "-fx-padding: 6px;");
                }
            }
        });
    }

    // ── CHART ────────────────────────────────────────────────────────────

    private void setupChart() {
        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá đấu");
        bidChart.getData().add(priceSeries);

        // Dark theme
        bidChart.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-plot-background-color: #0d0d1a;" +
                        "-fx-horizontal-grid-lines-visible: true;" +
                        "-fx-vertical-grid-lines-visible: false;"
        );
        bidChart.setLegendVisible(false);
        bidChart.setCreateSymbols(true);
        bidChart.setAnimated(true);

        xAxis.setStyle("-fx-tick-label-fill: #666; -fx-font-size: 10;");
        yAxis.setStyle("-fx-tick-label-fill: #888; -fx-font-size: 10;");
        yAxis.setLabel("Giá (đ)");
        yAxis.setForceZeroInRange(false);

        // CSS đường line vàng — áp dụng sau khi scene load
        Platform.runLater(() -> {
            if (bidChart.lookup(".chart-series-line") != null) {
                bidChart.lookup(".chart-series-line").setStyle(
                        "-fx-stroke: #f0a500; -fx-stroke-width: 2.5px;");
            }
            // Chart area background
            if (bidChart.lookup(".chart-plot-background") != null) {
                bidChart.lookup(".chart-plot-background").setStyle(
                        "-fx-background-color: #0d0d1a;");
            }
        });
    }

    // ── COUNTDOWN ────────────────────────────────────────────────────────

    private void startCountdown() {
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (secondsLeft > 0) {
                secondsLeft--;
                int h = secondsLeft / 3600;
                int m = (secondsLeft % 3600) / 60;
                int s = secondsLeft % 60;
                countdownLabel.setText(String.format("%02d:%02d:%02d", h, m, s));

                // Đỏ khi còn dưới 60 giây
                if (secondsLeft <= 60) {
                    countdownLabel.setStyle(
                            "-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #ef4444;");
                }
                // Cam khi còn dưới 5 phút
                else if (secondsLeft <= 300) {
                    countdownLabel.setStyle(
                            "-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #f97316;");
                }
            } else {
                countdownLabel.setText("Đã kết thúc");
                countdownLabel.setStyle(
                        "-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #666;");
                countdown.stop();
            }
        }));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
    }

    // ── BACK BUTTON ──────────────────────────────────────────────────────

    private void setupBackButton() {
        backButton.setOnAction(event -> {
            if (countdown != null) countdown.stop();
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

    // ── ĐẶT GIÁ ─────────────────────────────────────────────────────────

    @FXML
    private void handleBid() {
        String input = bidField.getText().trim();

        if (input.isEmpty()) {
            showError("⚠️ Vui lòng nhập giá đặt!");
            return;
        }

        try {
            // Cho phép nhập cả dấu phẩy, chỉ giữ số
            long bidAmount = Long.parseLong(input.replaceAll("[^0-9]", ""));

            if (bidAmount <= currentPrice) {
                showError("⚠️ Giá phải cao hơn " + formatPrice(currentPrice) + "!");
                return;
            }

            // Cập nhật giá
            currentPrice = bidAmount;
            currentPriceLabel.setText(formatPrice(currentPrice));

            String time = LocalTime.now().format(TIME_FMT);

            // Thêm vào bảng + chart
            addBidRow("Bạn 🏆", bidAmount, time);
            updateBidCount();

            bidField.clear();
            bidErrorLabel.setText("✅ Đặt giá thành công! Bạn đang dẫn đầu.");
            bidErrorLabel.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 11;");

            // Cập nhật màu giá label thành xanh 1 giây
            currentPriceLabel.setStyle(
                    "-fx-font-size: 30; -fx-font-weight: bold; -fx-text-fill: #4ade80;");
            Timeline flash = new Timeline(new KeyFrame(Duration.seconds(1.5), e ->
                    currentPriceLabel.setStyle(
                            "-fx-font-size: 30; -fx-font-weight: bold; -fx-text-fill: #f0a500;")
            ));
            flash.play();

        } catch (NumberFormatException e) {
            showError("⚠️ Giá không hợp lệ! Chỉ nhập số nguyên.");
        }
    }

    // ── HELPERS ──────────────────────────────────────────────────────────

    private void showError(String msg) {
        bidErrorLabel.setText(msg);
        bidErrorLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 11;");
    }

    private void updateBidCount() {
        if (bidCountLabel != null)
            bidCountLabel.setText(bidCount + " lượt");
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
        } catch (Exception e) {
            return 0;
        }
    }
}