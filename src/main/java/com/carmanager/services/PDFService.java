package com.carmanager.services;

import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class PDFService {

    public static void mergePdfs(List<File> sourceFiles, File destination) throws IOException {
        PDFMergerUtility merger = new PDFMergerUtility();

        for (File file : sourceFiles) {
            if (file != null && file.exists()) {
                merger.addSource(file);
            }
        }

        merger.setDestinationFileName(destination.getAbsolutePath());
        merger.mergeDocuments(null);
    }

    // Validate if a file is a PDF
    public static boolean isValidPdf(File file) {
        if (file == null || !file.exists())
            return false;
        try (PDDocument doc = PDDocument.load(file)) {
            return !doc.isEncrypted(); // Optional: Check for encryption if needed
        } catch (IOException e) {
            return false;
        }
    }
}
