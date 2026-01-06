package com.carmanager.controllers;

import com.carmanager.services.BackupService;
import com.carmanager.services.DatabaseService;
import javafx.application.Platform;
import javafx.fxml.FXML;

public class MainController {

    @FXML
    public void initialize() {
        // Initialize Database
        DatabaseService.initialize();

        // Setup Backup on Exit
        Platform.runLater(() -> {
            // Can add specific logic here if needed
        });
    }
}
