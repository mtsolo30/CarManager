package com.carmanager.models;

import java.time.LocalDate;

public class Owner {
    private int id;
    private int carId;
    private String ownerName;
    private String idPdfPath;
    private LocalDate transferDate;
    private int ownerOrder;

    public Owner() {
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCarId() {
        return carId;
    }

    public void setCarId(int carId) {
        this.carId = carId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getIdPdfPath() {
        return idPdfPath;
    }

    public void setIdPdfPath(String idPdfPath) {
        this.idPdfPath = idPdfPath;
    }

    public LocalDate getTransferDate() {
        return transferDate;
    }

    public void setTransferDate(LocalDate transferDate) {
        this.transferDate = transferDate;
    }

    public int getOwnerOrder() {
        return ownerOrder;
    }

    public void setOwnerOrder(int ownerOrder) {
        this.ownerOrder = ownerOrder;
    }
}
