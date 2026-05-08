package com.auction.auctionsystem;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class LoginController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label errorLabel;
    @FXML private Label registerLink;

    @FXML
    public void initialize() {
        registerLink.setOnMouseClicked(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/register-view.fxml"));
                Scene scene = new Scene(loader.load(), 900, 650);
                Stage stage = (Stage) emailField.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) { e.printStackTrace(); }
        });
    }

    @FXML
    private void handleLogin() {
        String email    = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Vui lòng nhập đầy đủ thông tin!");
            return;
        }

        // Tìm trong danh sách đã đăng ký
        String[] found = null;
        for (String[] user : RegisterController.userList) {
            if (user[1].equals(email) && user[2].equals(password)) {
                found = user;
                break;
            }
        }

        // Tài khoản demo mặc định
        if (found == null) {
            if (email.equals("admin@demo.com")  && password.equals("admin123"))
                found = new String[]{"Admin Demo",  email, password, "Admin"};
            else if (email.equals("seller@demo.com") && password.equals("seller123"))
                found = new String[]{"Seller Demo", email, password, "Seller"};
            else if (email.equals("bidder@demo.com") && password.equals("bidder123"))
                found = new String[]{"Bidder Demo", email, password, "Bidder"};
        }

        if (found == null) {
            errorLabel.setText("Email hoặc mật khẩu không đúng!");
            return;
        }

        String role = found[3];
        String name = found[0];

        try {
            Stage stage = (Stage) emailField.getScene().getWindow();

            if ("Admin".equals(role)) {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/admin-view.fxml"));
                stage.setScene(new Scene(loader.load(), 1100, 700));

            } else if ("Seller".equals(role)) {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/seller-view.fxml"));
                Scene scene = new Scene(loader.load(), 1100, 700);
                stage.setScene(scene);
                SellerController ctrl = loader.getController();
                com.auction.model.user.Seller seller =
                        new com.auction.model.user.Seller(email, password, email, name);
                ctrl.setSeller(seller);

            } else {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/bidder-dashboard-view.fxml"));
                Scene scene = new Scene(loader.load(), 1200, 750);
                stage.setScene(scene);
                BidderDashboardController ctrl = loader.getController();
                com.auction.model.user.Bidder bidder =
                        new com.auction.model.user.Bidder(email, password, email, name, 50_000_000);
                ctrl.setBidder(bidder);
            }
            stage.show();
        } catch (IOException e) {
            errorLabel.setText("Lỗi hệ thống!");
            e.printStackTrace();
        }
    }
}