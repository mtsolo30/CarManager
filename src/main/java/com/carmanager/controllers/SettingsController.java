package com.carmanager.controllers;

import com.carmanager.services.BackupService;
import com.carmanager.services.PathService;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.DirectoryChooser;

import java.io.File;
import java.util.prefs.Preferences;

public class SettingsController {

    @FXML
    private TextField backupPathField;
    @FXML
    private Label backupStatusLabel;
    @FXML
    private CheckBox googleDriveCheckBox;
    @FXML
    private TextField googleDrivePathField;
    @FXML
    private Label googleDriveStatusLabel;

    private Preferences prefs = Preferences.userNodeForPackage(BackupService.class);

    @FXML
    public void initialize() {
        loadSettings();

        // Enable/disable Google Drive path when checkbox changes
        googleDrivePathField.setDisable(!googleDriveCheckBox.isSelected());
        googleDriveCheckBox.selectedProperty().addListener((obs, oldV, newV) -> {
            googleDrivePathField.setDisable(!newV);
        });
    }

    private void loadSettings() {
        // Load backup path (default to "Backups" folder)
        String backupPath = prefs.get("backup_path", PathService.getBackupsDir().getAbsolutePath());
        backupPathField.setText(backupPath);
        BackupService.setBackupPath(backupPath);

        // Load Google Drive settings
        boolean googleDriveEnabled = prefs.getBoolean("google_drive_enabled", false);
        googleDriveCheckBox.setSelected(googleDriveEnabled);
        BackupService.setGoogleDriveEnabled(googleDriveEnabled);

        String googleDrivePath = prefs.get("google_drive_path", "");
        googleDrivePathField.setText(googleDrivePath);
        BackupService.setGoogleDrivePath(googleDrivePath);
    }

    @FXML
    private void handleBrowseBackupPath() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("اختر مسار النسخ الاحتياطي");

        // Set initial directory
        File currentPath = new File(backupPathField.getText());
        if (currentPath.exists()) {
            chooser.setInitialDirectory(currentPath);
        }

        File selectedDir = chooser.showDialog(backupPathField.getScene().getWindow());
        if (selectedDir != null) {
            backupPathField.setText(selectedDir.getAbsolutePath());
        }
    }

    @FXML
    private void handleBrowseGoogleDrivePath() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("اختر مجلد Google Drive");

        File selectedDir = chooser.showDialog(googleDrivePathField.getScene().getWindow());
        if (selectedDir != null) {
            googleDrivePathField.setText(selectedDir.getAbsolutePath());
        }
    }

    @FXML
    private void handleManualBackup() {
        try {
            backupStatusLabel.setText("جاري النسخ...");
            BackupService.performBackup();
            backupStatusLabel.setText("✓ تم النسخ الاحتياطي بنجاح");

            // Clear status after 3 seconds
            new Thread(() -> {
                try {
                    Thread.sleep(3000);
                    javafx.application.Platform.runLater(() -> backupStatusLabel.setText(""));
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();

        } catch (Exception e) {
            backupStatusLabel.setText("✗ فشل النسخ الاحتياطي");
            showAlert(Alert.AlertType.ERROR, "خطأ", "فشل النسخ الاحتياطي: " + e.getMessage());
        }
    }

    @FXML
    private void handleSaveSettings() {
        // Validate paths
        String backupPath = backupPathField.getText().trim();
        if (backupPath.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "تنبيه", "يرجى تحديد مسار النسخ الاحتياطي.");
            return;
        }

        // Save backup path
        prefs.put("backup_path", backupPath);
        BackupService.setBackupPath(backupPath);

        // Save Google Drive settings
        boolean gdEnabled = googleDriveCheckBox.isSelected();
        prefs.putBoolean("google_drive_enabled", gdEnabled);
        BackupService.setGoogleDriveEnabled(gdEnabled);

        if (gdEnabled) {
            String googleDrivePath = googleDrivePathField.getText().trim();
            if (!googleDrivePath.isEmpty()) {
                prefs.put("google_drive_path", googleDrivePath);
                BackupService.setGoogleDrivePath(googleDrivePath);
            }
        }

        showAlert(Alert.AlertType.INFORMATION, "نجاح", "تم حفظ الإعدادات بنجاح.");
    }

    @FXML
    private void handleResetToDefault() {
        backupPathField.setText(PathService.getBackupsDir().getAbsolutePath());
        googleDriveCheckBox.setSelected(false);
        googleDrivePathField.clear();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
