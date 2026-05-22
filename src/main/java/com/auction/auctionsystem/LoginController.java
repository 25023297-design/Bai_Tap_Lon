package com.auction.auctionsystem;

import com.auction.client.ServerClient;
import com.auction.model.user.Bidder;
import com.auction.model.user.Seller;
import com.auction.model.user.User;
import com.auction.server.Response;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class LoginController {

    static final int APP_WIDTH   = 1200;
    static final int APP_HEIGHT  = 750;
    static final int AUTH_WIDTH  = 900;
    static final int AUTH_HEIGHT = 600;

    @FXML private TextField     emailField;
    @FXML private PasswordField passwordField;
    @FXML private Button        loginButton;
    @FXML private Label         errorLabel;
    @FXML private Label         registerLink;

    @FXML
    public void initialize() {
        registerLink.setOnMouseClicked(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/auctionsystem/register-view.fxml"));
                Stage stage = (Stage) emailField.getScene().getWindow();
                stage.setScene(new Scene(loader.load(), AUTH_WIDTH, AUTH_HEIGHT));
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

        // Gửi request LOGIN qua socket → Server
        Response resp = ServerClient.getInstance().send("LOGIN", email, password);

        if (!resp.isSuccess()) {
            errorLabel.setText(resp.getMessage());
            return;
        }

        User user = (User) resp.getData();

        // Reload lại user trong AuctionManager trên server
        ServerClient.getInstance().send("RELOAD_USER", email);

        try {
            Stage stage = (Stage) emailField.getScene().getWindow();

            switch (user.getRole()) {
                case ADMIN -> {
                    FXMLLoader loader = new FXMLLoader(
                            getClass().getResource("/auctionsystem/admin-view.fxml"));
                    stage.setScene(new Scene(loader.load(), APP_WIDTH, APP_HEIGHT));
                }
                case SELLER -> {
                    Seller seller = (Seller) user;
                    FXMLLoader loader = new FXMLLoader(
                            getClass().getResource("/auctionsystem/seller-view.fxml"));
                    Scene scene = new Scene(loader.load(), APP_WIDTH, APP_HEIGHT);
                    SellerController ctrl = loader.getController();
                    ctrl.setSeller(seller);
                    stage.setScene(scene);
                }
                case BIDDER -> {
                    Bidder bidder = (Bidder) user;
                    FXMLLoader loader = new FXMLLoader(
                            getClass().getResource("/auctionsystem/bidder-dashboard-view.fxml"));
                    Scene scene = new Scene(loader.load(), APP_WIDTH, APP_HEIGHT);
                    BidderDashboardController ctrl = loader.getController();
                    ctrl.setBidder(bidder);
                    stage.setScene(scene);
                }
            }
            stage.show();

        } catch (IOException e) {
            errorLabel.setText("Lỗi hệ thống: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
