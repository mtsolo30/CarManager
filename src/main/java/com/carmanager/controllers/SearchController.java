package com.carmanager.controllers;

import com.carmanager.models.Car;
import com.carmanager.services.DatabaseService;
import com.carmanager.services.PathService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Callback;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;

public class SearchController {

    @FXML
    private TextField searchField;
    @FXML
    private TableView<Car> carsTable;
    @FXML
    private TableColumn<Car, Void> colActions; // Actions Column
    @FXML
    private TableColumn<Car, String> colSerial;
    @FXML
    private TableColumn<Car, String> colMake;
    @FXML
    private TableColumn<Car, String> colSeller;
    @FXML
    private TableColumn<Car, String> colEntryDate;
    @FXML
    private TableColumn<Car, String> colStatus;
    @FXML
    private TableColumn<Car, String> colCustomer;
    @FXML
    private TableColumn<Car, String> colSaleDate;
    @FXML
    private ComboBox<String> statusCombo;

    private ObservableList<Car> carList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Initialize Status Combo
        statusCombo.setItems(FXCollections.observableArrayList(
                "الكل", "متوفرة", "مباعة", "مباعة - وكالة خالص", "مباعة - وكالة غير خالص"));
        statusCombo.setValue("الكل");
        statusCombo.valueProperty().addListener((obs, oldV, newV) -> handleSearch());

        // Actions Column Logic
        colActions.setCellFactory(new Callback<TableColumn<Car, Void>, TableCell<Car, Void>>() {
            @Override
            public TableCell<Car, Void> call(TableColumn<Car, Void> param) {
                return new TableCell<Car, Void>() {
                    private final Button btnSell = new Button("بيع");
                    private final MenuButton menuBtn = new MenuButton("خيارات");
                    private final HBox pane = new HBox(10, btnSell, menuBtn);

                    {
                        pane.setAlignment(javafx.geometry.Pos.CENTER_RIGHT); // Align Right
                        pane.setPadding(new javafx.geometry.Insets(0, 10, 0, 0)); // Add right padding
                        menuBtn.getStyleClass().add("button-secondary");
                        // btnSell style default (primary)
                        btnSell.setOnAction(e -> {
                            Car car = getTableView().getItems().get(getIndex());
                            openSellDialog(car);
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setGraphic(null);
                        } else {
                            Car car = getTableView().getItems().get(getIndex());

                            // Configure Menu Items (Common)
                            menuBtn.getItems().clear();

                            // 1. View File
                            MenuItem viewItem = new MenuItem("عرض الملف");
                            viewItem.setOnAction(e -> openPdf(car.getPdfPath()));
                            menuBtn.getItems().add(viewItem);

                            // 2. Edit Car
                            MenuItem editCarItem = new MenuItem("تعديل بيانات السيارة");
                            editCarItem.setOnAction(e -> openAddCarDialog(car));
                            menuBtn.getItems().add(editCarItem);

                            // 3. Delete Car
                            MenuItem deleteItem = new MenuItem("حذف السيارة نهائياً");
                            deleteItem.setStyle("-fx-text-fill: red;");
                            deleteItem.setOnAction(e -> handleDeleteCar(car));
                            menuBtn.getItems().add(deleteItem);

                            // Separator
                            menuBtn.getItems().add(new SeparatorMenuItem());

                            if (car.getSaleDate() == null) {
                                // AVAILABLE
                                // Show Sell Button, hide extra menu items
                                btnSell.setVisible(true);
                                btnSell.setManaged(true);

                                // Pane structure is [BtnSell, MenuBtn]

                            } else {
                                // SOLD
                                // Hide Sell Button
                                btnSell.setVisible(false);
                                btnSell.setManaged(false);

                                // Add Sold-specific menu items
                                // 4. View ID
                                MenuItem viewIdItem = new MenuItem("عرض بطاقة التعريف");
                                viewIdItem.setOnAction(e -> openAllIds(car));
                                menuBtn.getItems().add(viewIdItem);

                                // 5. Edit Sale
                                MenuItem editSaleItem = new MenuItem("تعديل عملية البيع");
                                editSaleItem.setOnAction(e -> openSellDialog(car));
                                menuBtn.getItems().add(editSaleItem);

                                // 6. Cancel Sale
                                MenuItem cancelSaleItem = new MenuItem("إلغاء البيع");
                                cancelSaleItem.setStyle("-fx-text-fill: red;");
                                cancelSaleItem.setOnAction(e -> handleCancelSale(car));
                                menuBtn.getItems().add(cancelSaleItem);
                            }

                            setGraphic(pane);
                        }
                    }
                };
            }
        });

        colSerial.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getSerialNumber()));
        colMake.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getMake()));
        colSeller.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getSellerName()));
        colEntryDate.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEntryDate().toString()));

        colStatus.setCellValueFactory(data -> {
            Car c = data.getValue();
            if (c.getSaleDate() == null) {
                return new SimpleStringProperty("متوفرة");
            } else {
                // Sold
                if (c.isAgency()) {
                    if ("غير خالص".equals(c.getAgencyStatus())) {
                        return new SimpleStringProperty("مباعة (وكالة غير خالصة)");
                    } else {
                        return new SimpleStringProperty("مباعة (وكالة خاصة)");
                    }
                }
                return new SimpleStringProperty("مباعة");
            }
        });

        colStatus.setCellFactory(column -> new TableCell<Car, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : item);

                // Clear previous styles
                getStyleClass().removeAll("status-available", "status-sold");

                if (item != null) {
                    // Check if text indicates "Urgent" (Agency Not Cleared)
                    if (item.contains("وكالة غير خالصة")) {
                        getStyleClass().add("status-sold"); // Red
                    } else if (item.equals("متوفرة")) {
                        getStyleClass().add("status-available"); // Green (Available only)
                    }
                    // Else: Normal Sold / Agency Cleared -> No class -> Standard/Black
                }
            }
        });

        colCustomer.setCellValueFactory(data -> {
            Car c = data.getValue();
            if (c.getSaleDate() != null) {
                // Sold - show owner chain
                String chain = DatabaseService.getOwnerChain(c.getId());
                return new SimpleStringProperty(chain.isEmpty() ? c.getCustomerName() : chain);
            }
            return new SimpleStringProperty(c.getCustomerName());
        });
        colSaleDate.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getSaleDate() != null ? data.getValue().getSaleDate().toString() : ""));

        carsTable.setItems(carList);

        // Make columns resize to fill available space
        carsTable.widthProperty().addListener((obs, oldWidth, newWidth) -> {
            double tableWidth = newWidth.doubleValue();
            // Calculate total width (adjust these ratios as needed)
            colActions.setPrefWidth(tableWidth * 0.18); // 18%
            colSerial.setPrefWidth(tableWidth * 0.12); // 12%
            colMake.setPrefWidth(tableWidth * 0.10); // 10%
            colSeller.setPrefWidth(tableWidth * 0.11); // 11%
            colEntryDate.setPrefWidth(tableWidth * 0.09); // 9%
            colStatus.setPrefWidth(tableWidth * 0.13); // 13%
            colCustomer.setPrefWidth(tableWidth * 0.20); // 20%
            colSaleDate.setPrefWidth(tableWidth * 0.07); // 7%
            // Total = 100%
        });

        // Live search listener
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            handleSearch();
        });

        // Load initial data
        handleSearch();
    }

    @FXML
    void handleSearch() {
        String query = searchField.getText().trim();
        java.util.List<Car> allResults = DatabaseService.searchCars(query);

        // Filter based on Status
        String filter = statusCombo.getValue();
        if (filter != null && !filter.equals("الكل")) {
            java.util.List<Car> filtered = new java.util.ArrayList<>();
            for (Car c : allResults) {
                boolean match = false;
                switch (filter) {
                    case "متوفرة":
                        match = (c.getSaleDate() == null);
                        break;
                    case "مباعة":
                        // Normal Sold (No Agency)
                        match = (c.getSaleDate() != null && !c.isAgency());
                        break;
                    case "مباعة - وكالة خالص":
                        match = (c.getSaleDate() != null && c.isAgency() && "خالص".equals(c.getAgencyStatus()));
                        break;
                    case "مباعة - وكالة غير خالص":
                        match = (c.getSaleDate() != null && c.isAgency() && "غير خالص".equals(c.getAgencyStatus()));
                        break;
                }
                if (match)
                    filtered.add(c);
            }
            allResults = filtered;
        }

        carList.clear();
        carList.addAll(allResults);
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        statusCombo.setValue("الكل");
        handleSearch();
    }

    // Helper method to open PDF
    private void openPdf(String path) {
        if (path == null || path.isEmpty()) {
            showAlert("لا يوجد ملف مرفق.");
            return;
        }
        try {
            File pdfFile = new File(path);
            if (pdfFile.exists()) {
                Desktop.getDesktop().open(pdfFile);
            } else {
                showAlert("الملف غير موجود: " + path);
            }
        } catch (IOException e) {
            showAlert("خطأ في فتح الملف: " + e.getMessage());
        }
    }

    // Helper method to open Sell Dialog
    private void openSellDialog(Car car) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/SellCarDialog.fxml"));
            Parent root = loader.load();

            SaleController controller = loader.getController();
            controller.setCar(car);
            controller.setSearchController(this); // To refresh after sale

            Stage stage = new Stage();
            stage.setTitle("بيع سيارة - " + car.getSerialNumber());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("خطأ في فتح نافذة البيع.");
        }
    }

    private void openAddCarDialog(Car car) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AddCarView.fxml"));
            Parent root = loader.load();

            AddCarController controller = loader.getController();
            controller.setSearchController(this);
            controller.setCar(car); // Edit Mode

            Stage stage = new Stage();
            stage.setTitle("تعديل بيانات السيارة - " + car.getSerialNumber());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("خطأ في فتح نافذة التعديل.");
        }
    }

    private void handleDeleteCar(Car car) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("تأكيد الحذف");
        alert.setHeaderText("حذف السيارة: " + car.getSerialNumber());
        alert.setContentText(
                "هل أنت متأكد من حذف هذه السيارة نهائياً؟ سيتم حذف جميع الملفات المرتبطة بها ولا يمكن التراجع.");

        java.util.Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            // 1. Get paths before DB deletion
            String carPdfPath = car.getPdfPath();
            String serial = car.getSerialNumber();

            // 2. DB Deletion
            if (DatabaseService.deleteCar(car)) {
                // 3. Physical File Deletion
                deleteFile(carPdfPath);
                deleteAssociatedIds(serial);

                handleSearch(); // Refresh
            } else {
                showAlert("فشل حذف السيارة.");
            }
        }
    }

    private void handleCancelSale(Car car) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("تأكيد إلغاء البيع");
        alert.setHeaderText("إلغاء بيع السيارة: " + car.getSerialNumber());
        alert.setContentText(
                "هل أنت متأكد من إلغاء عملية البيع؟ سيتم حذف ملفات الهوية المرتبطة وتعود السيارة 'متوفرة'.");

        java.util.Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            String serial = car.getSerialNumber();
            if (DatabaseService.cancelSale(car)) {
                // Physical ID Deletion
                deleteAssociatedIds(serial);

                handleSearch(); // Refresh
            } else {
                showAlert("فشل إلغاء البيع.");
            }
        }
    }

    private void deleteFile(String path) {
        if (path == null || path.isEmpty())
            return;
        File file = new File(path);
        if (file.exists()) {
            if (file.delete()) {
                System.out.println("Deleted file: " + path);
            } else {
                System.err.println("Failed to delete file: " + path);
            }
        }
    }

    private void deleteAssociatedIds(String serialNumber) {
        File idsDir = PathService.getIdsDir();
        if (!idsDir.exists() || !idsDir.isDirectory())
            return;

        // Pattern matching: id_<serial>.pdf or id<N>_<serial>.pdf
        File[] files = idsDir
                .listFiles((dir, name) -> (name.startsWith("id_") && name.endsWith(serialNumber + ".pdf")) ||
                        (name.startsWith("id") && name.contains("_" + serialNumber + ".pdf")));

        if (files != null) {
            for (File f : files) {
                if (f.delete()) {
                    System.out.println("Deleted ID file: " + f.getName());
                }
            }
        }
    }

    // Helper method to open all ID files for ownership chain
    private void openAllIds(Car car) {
        int ownerCount = DatabaseService.getOwnerCount(car.getId());
        if (ownerCount == 0) {
            showAlert("لا توجد ملفات هوية مسجلة لهذه السيارة.");
            return;
        }

        File idsDir = PathService.getIdsDir();
        for (int i = 1; i <= ownerCount; i++) {
            String idFileName = (i == 1 ? "id_" : "id" + i + "_") + car.getSerialNumber() + ".pdf";
            File idFile = new File(idsDir, idFileName);

            if (idFile.exists()) {
                try {
                    Desktop.getDesktop().open(idFile);
                    // Small delay between opening multiple files
                    Thread.sleep(300);
                } catch (IOException | InterruptedException e) {
                    showAlert("خطأ في فتح الملف: " + idFileName);
                }
            } else {
                showAlert("الملف غير موجود: " + idFileName);
            }
        }
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
