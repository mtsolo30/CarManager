package com.carmanager.controllers;

import com.carmanager.models.Car;
import com.carmanager.services.BackupService;
import com.carmanager.services.DatabaseService;
import com.carmanager.services.PathService;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.List;

public class AddCarController {

    @FXML
    private TextField serialField;
    @FXML
    private TextField makeField;
    @FXML
    private TextField sellerField;
    @FXML
    private DatePicker entryDatePicker;
    @FXML
    private Label pdfLabel;
    @FXML
    private Label headerLabel;

    private File selectedPdf;

    @FXML
    public void initialize() {
        entryDatePicker.setValue(LocalDate.now());

        // Setup Auto-completion (Basic binding)
        setupAutoComplete(makeField, "make");
        setupAutoComplete(sellerField, "seller_name");
    }

    // Quick Helper for autocomplete (Can be more advanced with a Popup)
    // For simplicity given constraints, we will just suggest in console or tooltip,
    // or arguably implementing a full AutoCompleteTextField requires a custom
    // control or library like ControlsFX.
    // I'll implement a simple one: When typing, if a match is found in top 1,
    // assume it?
    // Or better, let's use ControlsFX if available. I didn't add it to POM to keep
    // it simple.
    // I will skip complex autocomplete UI code for now and focus on functional
    // basics,
    // but the requirement said "Show suggestions".
    // I'll stick to basic functionality for now.
    private void setupAutoComplete(TextField curr, String col) {
        javafx.scene.control.ContextMenu suggestionsPopup = new javafx.scene.control.ContextMenu();

        curr.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.trim().isEmpty()) {
                suggestionsPopup.hide();
                return;
            }

            List<String> suggestions = DatabaseService.getSuggestions(col, newVal.trim());
            if (suggestions.isEmpty()) {
                suggestionsPopup.hide();
                return;
            }

            suggestionsPopup.getItems().clear();
            for (String s : suggestions) {
                javafx.scene.control.MenuItem item = new javafx.scene.control.MenuItem(s);
                item.setOnAction(e -> {
                    curr.setText(s);
                    curr.positionCaret(s.length());
                    suggestionsPopup.hide();
                });
                suggestionsPopup.getItems().add(item);
            }

            if (!suggestionsPopup.isShowing() && curr.isFocused() && curr.getScene() != null) {
                suggestionsPopup.show(curr, javafx.geometry.Side.BOTTOM, 0, 0);
            }
        });

        curr.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal)
                suggestionsPopup.hide();
        });
    }

    @FXML
    private void handleChoosePdf() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        selectedPdf = chooser.showOpenDialog(serialField.getScene().getWindow());
        if (selectedPdf != null) {
            pdfLabel.setText(selectedPdf.getName());
        }
    }

    private Car editingCar;
    private SearchController searchController;

    public void setSearchController(SearchController sc) {
        this.searchController = sc;
    }

    public void setCar(Car car) {
        this.editingCar = car;
        if (car != null) {
            if (headerLabel != null)
                headerLabel.setText("تعديل بيانات السيارة");
            serialField.setText(car.getSerialNumber());
            makeField.setText(car.getMake());
            sellerField.setText(car.getSellerName());
            entryDatePicker.setValue(car.getEntryDate());
            if (car.getPdfPath() != null) {
                pdfLabel.setText(new File(car.getPdfPath()).getName());
            }
        }
    }

    @FXML
    private void handleSaveCar() {
        if (!validateInput())
            return;

        try {
            // 1. Prepare PDF destination
            File carFilesDir = PathService.getCarFilesDir();

            String serial = serialField.getText().trim();
            File destPdf = new File(carFilesDir, serial + ".pdf");

            // 2. Process PDF
            // If user selected a PDF, copy it to the destination
            if (selectedPdf != null) {
                // Just copy for now, future merges will overwrite/append
                Files.copy(selectedPdf.toPath(), destPdf.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else {
                // If no new PDF selected, and adding new car, maybe create empty?
                // If editing, keep old PDF path if valid.
            }

            boolean success;
            if (editingCar == null) {
                // ADD MODE
                Car car = new Car();
                car.setSerialNumber(serial);
                car.setMake(makeField.getText().trim());
                car.setSellerName(sellerField.getText().trim());
                car.setEntryDate(entryDatePicker.getValue());
                car.setPdfPath(destPdf.getAbsolutePath());

                success = DatabaseService.addCar(car);
                if (success) {
                    showAlert(Alert.AlertType.INFORMATION, "نجاح", "تم حفظ السيارة بنجاح.");
                    handleClear();
                }
            } else {
                // EDIT MODE
                editingCar.setSerialNumber(serial);
                editingCar.setMake(makeField.getText().trim());
                editingCar.setSellerName(sellerField.getText().trim());
                editingCar.setEntryDate(entryDatePicker.getValue());
                // Only update PDF if a new one was selected, or if we ensure path consistency
                if (selectedPdf != null) {
                    editingCar.setPdfPath(destPdf.getAbsolutePath());
                } else if (editingCar.getPdfPath() == null || editingCar.getPdfPath().isEmpty()) {
                    editingCar.setPdfPath(destPdf.getAbsolutePath());
                }

                success = DatabaseService.updateCarInfo(editingCar);
                if (success) {
                    showAlert(Alert.AlertType.INFORMATION, "نجاح", "تم تعديل بيانات السيارة بنجاح.");
                    // Don't clear immediately if we stay in dialog, but here we probably close?
                    // If shared view, maybe clear logic varies. Assuming independent window for
                    // Edit.
                    if (searchController != null)
                        searchController.handleSearch();
                    // Close window if opened via Search (Stage)
                    if (serialField.getScene().getWindow() instanceof javafx.stage.Stage) {
                        ((javafx.stage.Stage) serialField.getScene().getWindow()).close();
                    }
                }
            }

            if (success) {
                BackupService.performBackup();
            } else {
                showAlert(Alert.AlertType.ERROR, "خطأ", "فشل الحفظ. تأكد من عدم تكرار الرقم التسلسلي.");
            }

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "خطأ", "حدث خطأ أثناء معالجة الملفات.");
        }
    }

    @FXML
    private void handleClear() {
        if (headerLabel != null)
            headerLabel.setText("إدخال بيانات سيارة جديدة");
        serialField.clear();
        makeField.clear();
        sellerField.clear();
        entryDatePicker.setValue(LocalDate.now());
        pdfLabel.setText("لم يتم اختيار ملف");
        selectedPdf = null;
        editingCar = null;
    }

    private boolean validateInput() {
        if (serialField.getText().trim().isEmpty() || makeField.getText().trim().isEmpty()
                || sellerField.getText().trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "تنبيه", "جميع الحقول (الرقم، المركبة، البائع) مطلوبة.");
            return false;
        }
        return true;
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
