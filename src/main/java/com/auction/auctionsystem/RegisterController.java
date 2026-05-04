package com.auction.auctionsystem;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class RegisterController {

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label errorLabel;
    @FXML private Label loginLink;

    @FXML
    public void initialize() {
        roleComboBox.getItems().addAll("Bidder", "Seller");
        roleComboBox.setValue("Bidder");

        // Khi bấm "Đăng nhập ngay" → chuyển sang màn đăng nhập
        loginLink.setOnMouseClicked(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("login-view.fxml")
                );
                Scene scene = new Scene(loader.load(), 900, 600);
                Stage stage = (Stage) emailField.getScene().getWindow();
                stage.setScene(scene);
                stage.show();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleRegister() {
        String name = nameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String confirm = confirmPasswordField.getText();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("⚠️ Vui lòng nhập đầy đủ thông tin!");
            return;
        }
        if (!password.equals(confirm)) {
            errorLabel.setText("⚠️ Mật khẩu không khớp!");
            return;
        }
        System.out.println("Đăng ký thành công: " + email);
    }
}