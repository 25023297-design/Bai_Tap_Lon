package com.auction.auctionsystem;

import com.auction.AuctionDetailController;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import java.io.IOException;

public class AuctionListController {

    @FXML private FlowPane auctionGrid;
    @FXML private TextField searchField;

    private String[][] mockData = {
            {"🏺", "Bình cổ đời Thanh", "5,000,000 đ", "02:30:00", "RUNNING",
                    "Cổ vật", "Nguyễn Văn A", "Bình cổ đời Thanh thế kỷ 18, còn nguyên vẹn, có giá trị lịch sử cao."},
            {"💎", "Nhẫn kim cương", "15,000,000 đ", "01:15:00", "RUNNING",
                    "Trang sức", "Trần Thị B", "Nhẫn kim cương 1 carat, chứng nhận GIA, vàng 18K nguyên chất."},
            {"🖼️", "Tranh sơn dầu", "8,000,000 đ", "00:45:00", "RUNNING",
                    "Nghệ thuật", "Lê Văn C", "Tranh sơn dầu phong cảnh Việt Nam, kích thước 80x60cm."},
            {"🚗", "Xe Mercedes cổ", "120,000,000 đ", "03:00:00", "RUNNING",
                    "Xe cộ", "Phạm Văn D", "Mercedes W123 đời 1985, máy móc hoạt động tốt, nội thất nguyên bản."},
            {"⌚", "Đồng hồ Rolex", "45,000,000 đ", "00:20:00", "RUNNING",
                    "Đồng hồ", "Hoàng Thị E", "Rolex Submariner date 2020, full box & papers."},
            {"📱", "iPhone 15 Pro Max", "25,000,000 đ", "Sắp bắt đầu", "UPCOMING",
                    "Điện tử", "Vũ Văn F", "iPhone 15 Pro Max 256GB Natural Titanium, seal, bảo hành Apple 1 năm."},
            {"🎸", "Guitar Gibson", "12,000,000 đ", "Sắp bắt đầu", "UPCOMING",
                    "Nhạc cụ", "Đặng Thị G", "Gibson Les Paul Standard 2019, màu Honey Burst, kèm case gốc."},
            {"💻", "MacBook Pro M3", "35,000,000 đ", "Đã kết thúc", "FINISHED",
                    "Điện tử", "Bùi Văn H", "MacBook Pro 14 inch M3 Pro, 18GB RAM, 512GB SSD, màu Space Black."},
    };

    @FXML
    public void initialize() {
        loadAuctionCards();
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filterCards(newValue);
        });
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/auctionsystem/login-view.fxml")
            );
            Scene scene = new Scene(loader.load(), 900, 600);
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void filterAll() { loadAuctionCards(); }

    @FXML
    private void filterRunning() {
        auctionGrid.getChildren().clear();
        for (String[] item : mockData)
            if (item[4].equals("RUNNING"))
                auctionGrid.getChildren().add(createCard(item));
    }

    @FXML
    private void filterUpcoming() {
        auctionGrid.getChildren().clear();
        for (String[] item : mockData)
            if (item[4].equals("UPCOMING"))
                auctionGrid.getChildren().add(createCard(item));
    }

    @FXML
    private void filterFinished() {
        auctionGrid.getChildren().clear();
        for (String[] item : mockData)
            if (item[4].equals("FINISHED"))
                auctionGrid.getChildren().add(createCard(item));
    }

    private void loadAuctionCards() {
        auctionGrid.getChildren().clear();
        for (String[] item : mockData) {
            auctionGrid.getChildren().add(createCard(item));
        }
    }

    private void filterCards(String keyword) {
        auctionGrid.getChildren().clear();
        String lowerKeyword = keyword.toLowerCase().trim();

        for (String[] item : mockData) {
            if (lowerKeyword.isEmpty() ||
                    item[1].toLowerCase().contains(lowerKeyword) ||
                    item[5].toLowerCase().contains(lowerKeyword)) {
                auctionGrid.getChildren().add(createCard(item));
            }
        }

        if (auctionGrid.getChildren().isEmpty()) {
            Label noResult = new Label("Khong tim thay san pham nao!");
            noResult.setStyle("-fx-font-size: 16; -fx-text-fill: #888; -fx-padding: 40;");
            auctionGrid.getChildren().add(noResult);
        }
    }

    private VBox createCard(String[] item) {
        VBox card = new VBox(10);
        card.setPrefWidth(220);
        card.setPadding(new Insets(20));
        card.setAlignment(Pos.CENTER);
        card.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 3);"
        );

        Label icon = new Label(item[0]);
        icon.setStyle("-fx-font-size: 40;");

        Label name = new Label(item[1]);
        name.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #1a1a2e;");
        name.setWrapText(true);

        Label price = new Label(item[2]);
        price.setStyle("-fx-font-size: 13; -fx-text-fill: #f0a500; -fx-font-weight: bold;");

        Label timer = new Label("⏱ " + item[3]);
        timer.setStyle("-fx-font-size: 11; -fx-text-fill: #888;");

        Label badge = new Label();
        switch (item[4]) {
            case "RUNNING":
                badge.setText("🟢 Đang diễn ra");
                badge.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32;" +
                        "-fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;");
                break;
            case "UPCOMING":
                badge.setText("🔵 Sắp bắt đầu");
                badge.setStyle("-fx-background-color: #e3f2fd; -fx-text-fill: #1565c0;" +
                        "-fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;");
                break;
            default:
                badge.setText("⚫ Đã kết thúc");
                badge.setStyle("-fx-background-color: #f5f5f5; -fx-text-fill: #666;" +
                        "-fx-padding: 3 10; -fx-background-radius: 10; -fx-font-size: 11;");
        }

        Button bidBtn = new Button("Xem chi tiết →");
        bidBtn.setPrefWidth(180);
        bidBtn.setStyle(
                "-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                        "-fx-background-radius: 8; -fx-padding: 8; -fx-cursor: hand;" +
                        "-fx-font-size: 12;"
        );

        bidBtn.setOnAction(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/auction-detail-view.fxml")
                );
                Scene scene = new Scene(loader.load(), 1100, 700);
                AuctionDetailController controller = loader.getController();
                controller.setData(item);
                Stage stage = (Stage) bidBtn.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        card.getChildren().addAll(icon, name, price, timer, badge, bidBtn);
        return card;
    }
}
