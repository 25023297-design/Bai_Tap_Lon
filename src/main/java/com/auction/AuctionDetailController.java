package com.auction;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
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
    @FXML private Label startTimeLabel;
    @FXML private Label endTimeLabel;
    @FXML private Label descriptionLabel;
    @FXML private TextField bidField;
    @FXML private Button backButton;
    @FXML private TableView<String[]> bidHistoryTable;
    @FXML private TableColumn<String[], String> bidderCol;
    @FXML private TableColumn<String[], String> priceCol;
    @FXML private TableColumn<String[], String> timeCol;

    private long currentPrice = 5000000;
    private int secondsLeft = 9000;
    private Timeline countdown;

    @FXML
    public void initialize() {
        setupTable();
        startCountdown();
        setupBackButton();
        loadMockBidHistory();
    }

    // Nhận dữ liệu từ màn danh sách
    public void setData(String[] item) {
        productIcon.setText(item[0]);
        productName.setText(item[1]);
        currentPriceLabel.setText(item[2]);

        if (categoryLabel != null && item.length > 5)
            categoryLabel.setText(item[5]);
        if (sellerLabel != null && item.length > 6)
            sellerLabel.setText(item[6]);
        if (descriptionLabel != null && item.length > 7)
            descriptionLabel.setText(item[7]);

        // Cập nhật countdown từ dữ liệu
        secondsLeft = timeToSeconds(item[3]);

        // Cập nhật badge trạng thái
        switch (item[4]) {
            case "RUNNING":
                statusBadge.setText("🟢 Đang diễn ra");
                statusBadge.setStyle(
                        "-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32;" +
                                "-fx-padding: 4 12; -fx-background-radius: 10; -fx-font-size: 12;"
                );
                break;
            case "UPCOMING":
                statusBadge.setText("🔵 Sắp bắt đầu");
                statusBadge.setStyle(
                        "-fx-background-color: #e3f2fd; -fx-text-fill: #1565c0;" +
                                "-fx-padding: 4 12; -fx-background-radius: 10; -fx-font-size: 12;"
                );
                countdownLabel.setText("Chưa bắt đầu");
                if (countdown != null) countdown.stop();
                break;
            default:
                statusBadge.setText("⚫ Đã kết thúc");
                statusBadge.setStyle(
                        "-fx-background-color: #f5f5f5; -fx-text-fill: #666;" +
                                "-fx-padding: 4 12; -fx-background-radius: 10; -fx-font-size: 12;"
                );
                countdownLabel.setText("Đã kết thúc");
                if (countdown != null) countdown.stop();
                break;
        }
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

    private void setupTable() {
        bidderCol.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue()[0]));
        priceCol.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue()[1]));
        timeCol.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue()[2]));
    }

    private void loadMockBidHistory() {
        bidHistoryTable.getItems().addAll(
                new String[]{"Nguyễn Văn A", "5,000,000 đ", "10:30:00"},
                new String[]{"Trần Thị B", "4,500,000 đ", "10:15:00"},
                new String[]{"Lê Văn C", "4,000,000 đ", "10:00:00"},
                new String[]{"Phạm Thị D", "3,500,000 đ", "09:45:00"}
        );
    }

    private void startCountdown() {
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (secondsLeft > 0) {
                secondsLeft--;
                int h = secondsLeft / 3600;
                int m = (secondsLeft % 3600) / 60;
                int s = secondsLeft % 60;
                countdownLabel.setText(
                        String.format("%02d:%02d:%02d", h, m, s)
                );
            } else {
                countdownLabel.setText("Đã kết thúc");
                countdownLabel.setStyle(
                        "-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #888;"
                );
                countdown.stop();
            }
        }));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
    }

    private void setupBackButton() {
        backButton.setOnAction(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/auction-list-view.fxml")
                );
                Scene scene = new Scene(loader.load(), 1100, 700);
                Stage stage = (Stage) backButton.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleBid() {
        String input = bidField.getText().trim();

        if (input.isEmpty()) {
            bidErrorLabel.setText("⚠️ Vui lòng nhập giá đặt!");
            return;
        }

        try {
            long bidAmount = Long.parseLong(input);

            if (bidAmount <= currentPrice) {
                bidErrorLabel.setText(
                        "⚠️ Giá đặt phải cao hơn " + currentPrice + " đ!"
                );
                return;
            }

            currentPrice = bidAmount;
            currentPriceLabel.setText(String.format("%,d đ", currentPrice));

            String time = LocalTime.now()
                    .format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            bidHistoryTable.getItems().add(0,
                    new String[]{"Bạn", String.format("%,d đ", bidAmount), time}
            );

            bidField.clear();
            bidErrorLabel.setText("✅ Đặt giá thành công!");
            bidErrorLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-size: 11;");

        } catch (NumberFormatException e) {
            bidErrorLabel.setText("⚠️ Giá không hợp lệ!");
        }
    }
}