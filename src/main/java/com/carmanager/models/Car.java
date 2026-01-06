package com.carmanager.models;

import java.time.LocalDate;

public class Car {
    private int id;
    private String serialNumber; // الرقم التسلسلي
    private String make; // نوع المركبة
    private String sellerName; // البائع
    private LocalDate entryDate; // تاريخ الدخول
    private String customerName; // الزبون (في حالة البيع)
    private String customerIdPdfPath; // مسار ملف بطاقة تعريف الزبون
    private LocalDate saleDate; // تاريخ التسليم (البيع)
    private boolean agency; // الوكالة (نعم/لا)
    private String agencyStatus; // خالص / غير خالص (اذا كانت الوكالة نعم)
    private String pdfPath; // مسار ملف PDF الجامع

    public Car() {
    }

    public Car(String serialNumber, String make, String sellerName, LocalDate entryDate) {
        this.serialNumber = serialNumber;
        this.make = make;
        this.sellerName = sellerName;
        this.entryDate = entryDate;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getSellerName() {
        return sellerName;
    }

    public void setSellerName(String sellerName) {
        this.sellerName = sellerName;
    }

    public LocalDate getEntryDate() {
        return entryDate;
    }

    public void setEntryDate(LocalDate entryDate) {
        this.entryDate = entryDate;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerIdPdfPath() {
        return customerIdPdfPath;
    }

    public void setCustomerIdPdfPath(String customerIdPdfPath) {
        this.customerIdPdfPath = customerIdPdfPath;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDate saleDate) {
        this.saleDate = saleDate;
    }

    public boolean isAgency() {
        return agency;
    }

    public void setAgency(boolean agency) {
        this.agency = agency;
    }

    public String getAgencyStatus() {
        return agencyStatus;
    }

    public void setAgencyStatus(String agencyStatus) {
        this.agencyStatus = agencyStatus;
    }

    public String getPdfPath() {
        return pdfPath;
    }

    public void setPdfPath(String pdfPath) {
        this.pdfPath = pdfPath;
    }
}
