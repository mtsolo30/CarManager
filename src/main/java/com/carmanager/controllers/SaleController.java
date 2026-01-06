package com.carmanager.controllers;

import com.carmanager.models.Car;
import com.carmanager.models.Owner;
import com.carmanager.services.BackupService;
import com.carmanager.services.DatabaseService;
import com.carmanager.services.PathService;
import com.carmanager.services.PDFService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import java.time.LocalDate;
import java.util.Arrays;

public class SaleController {

    @FXML
    private Label carInfoLabel;
    @FXML
    private TextField customerField;
    @FXML
    private Label idPdfLabel;
    @FXML
    private DatePicker saleDatePicker;
    @FXML
    private CheckBox agencyCheck;
    @FXML
    private ComboBox<String> agencyStatusCombo;

    private Car currentCar;
    private File idFile;
    private SearchController searchController;
    private boolean isTransfer = false;

    @FXML
    public void initialize() {
        saleDatePicker.setValue(LocalDate.now());
        agencyStatusCombo.setItems(FXCollections.observableArrayList("خالص", "غير خالص"));

        agencyCheck.selectedProperty().addListener((obs, oldV, newV) -> {
            agencyStatusCombo.setDisable(!newV);
            if (newV) {
                agencyStatusCombo.setValue("غير خالص");
            }
        });
        agencyStatusCombo.setDisable(true);
    }

    public void setCar(Car car) {
        this.currentCar = car;
        carInfoLabel.setText("السيارة: " + car.getMake() + " - " + car.getSerialNumber());

        // Pre-fill if already sold/edited
        if (car.getCustomerName() != null)
            customerField.setText(car.getCustomerName());
        if (car.getSaleDate() != null)
            saleDatePicker.setValue(car.getSaleDate());
        agencyCheck.setSelected(car.isAgency());
        if (car.getAgencyStatus() != null)
            agencyStatusCombo.setValue(car.getAgencyStatus());
    }

    public void setSearchController(SearchController sc) {
        this.searchController = sc;
    }

    @FXML
    private void handleTransferOwnership() {
        if (currentCar == null || currentCar.getSaleDate() == null) {
            showAlert("هذه السيارة لم تُباع بعد.");
            return;
        }

        // Set transfer flag
        isTransfer = true;

        // Clear fields for new owner
        customerField.clear();
        customerField.setPromptText("اسم المالك الجديد");
        idFile = null;
        idPdfLabel.setText("غير محدد");
        saleDatePicker.setValue(LocalDate.now());

        showAlert("وضع نقل الملكية: يرجى إدخال بيانات المالك الجديد.");
    }

    @FXML
    private void handleUploadId() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        idFile = chooser.showOpenDialog(customerField.getScene().getWindow());
        if (idFile != null) {
            idPdfLabel.setText(idFile.getName());
        }
    }

    @FXML
    private void handleConfirmSale() {
        if (currentCar == null)
            return;
        if (customerField.getText().trim().isEmpty()) {
            showAlert("الرجاء إدخال اسم المشتري.");
            return;
        }

        try {
            currentCar.setCustomerName(customerField.getText().trim());
            currentCar.setSaleDate(saleDatePicker.getValue());
            currentCar.setAgency(agencyCheck.isSelected());
            currentCar.setAgencyStatus(agencyCheck.isSelected() ? agencyStatusCombo.getValue() : null);

            // Handle ownership tracking
            if (isTransfer) {
                // Transfer mode: Add new owner to chain
                int ownerCount = DatabaseService.getOwnerCount(currentCar.getId());
                int newOrder = ownerCount + 1;

                System.out.println("DEBUG: Transfer - Current owner count: " + ownerCount + ", New order: " + newOrder);

                if (idFile != null) {
                    File idsDir = PathService.getIdsDir();

                    // Sequential naming: id_123.pdf, id2_123.pdf, id3_123.pdf
                    String idFileName = (newOrder == 1 ? "id_" : "id" + newOrder + "_") + currentCar.getSerialNumber()
                            + ".pdf";
                    System.out.println("DEBUG: Creating ID file: " + idFileName);
                    File targetIdFile = new File(idsDir, idFileName);
                    Files.copy(idFile.toPath(), targetIdFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

                    // Add owner to database
                    DatabaseService.addOwner(
                            currentCar.getId(),
                            customerField.getText().trim(),
                            targetIdFile.getAbsolutePath(),
                            saleDatePicker.getValue(),
                            newOrder);

                    // Merge new ID to main PDF
                    File carFilesDir = PathService.getCarFilesDir();
                    File existingPdf = new File(currentCar.getPdfPath());
                    File finalPdf = new File(carFilesDir, currentCar.getSerialNumber() + ".pdf");
                    PDFService.mergePdfs(Arrays.asList(existingPdf, idFile), finalPdf);
                    currentCar.setPdfPath(finalPdf.getAbsolutePath());
                }

                // Update customer name to show chain
                String ownerChain = DatabaseService.getOwnerChain(currentCar.getId());
                currentCar.setCustomerName(ownerChain);
                currentCar.setSaleDate(saleDatePicker.getValue());

                // Update car in database
                DatabaseService.sellCar(currentCar);

            } else {
                // Initial sale: Add first owner
                if (idFile != null) {
                    File idsDir = PathService.getIdsDir();

                    File targetIdFile = new File(idsDir, "id_" + currentCar.getSerialNumber() + ".pdf");
                    Files.copy(idFile.toPath(), targetIdFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    currentCar.setCustomerIdPdfPath(targetIdFile.getAbsolutePath());

                    // Add first owner
                    DatabaseService.addOwner(
                            currentCar.getId(),
                            customerField.getText().trim(),
                            targetIdFile.getAbsolutePath(),
                            saleDatePicker.getValue(),
                            1);

                    // Merge ID to main PDF
                    File carFilesDir = PathService.getCarFilesDir();
                    File finalPdf = new File(carFilesDir, currentCar.getSerialNumber() + ".pdf");
                    File existingPdf = new File(currentCar.getPdfPath());
                    PDFService.mergePdfs(Arrays.asList(existingPdf, idFile), finalPdf);
                    currentCar.setPdfPath(finalPdf.getAbsolutePath());
                }

                // Update customer name
                currentCar.setCustomerName(customerField.getText().trim());
            }

            boolean success = DatabaseService.sellCar(currentCar);
            if (success) {
                showAlert("تمت عملية البيع بنجاح.");
                BackupService.performBackup();
                if (searchController != null)
                    searchController.handleSearch(); // Refresh list
                closeWindow();
            } else {
                showAlert("حدث خطأ أثناء الحفظ.");
            }

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("خطأ في معالجة الـ PDF: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        ((Stage) customerField.getScene().getWindow()).close();
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.show();
    }
}
