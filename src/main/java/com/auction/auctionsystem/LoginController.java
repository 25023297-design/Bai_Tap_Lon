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
        // Khi bấm "Đăng ký ngay" → chuyển sang màn đăng ký
        registerLink.setOnMouseClicked(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("register-view.fxml")
                );
                Scene scene = new Scene(loader.load(), 900, 650);
                Stage stage = (Stage) emailField.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleLogin() {
        String email = emailField.getText();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("⚠️ Vui lòng nhập đầy đủ thông tin!");
            return;
        }
        System.out.println("Đăng nhập: " + email);
    }
}