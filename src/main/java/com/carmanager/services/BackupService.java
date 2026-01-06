package com.carmanager.services;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.prefs.Preferences;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class BackupService {

    private static final String DB_NAME = PathService.getDbPath();
    private static final String GOOGLE_DRIVE_FOLDER_NAME = "CarManager_Backups"; // Assumes user syncs this folder

    private static Preferences prefs = Preferences.userNodeForPackage(BackupService.class);
    private static String customBackupPath = null;
    private static String customGoogleDrivePath = null;
    private static boolean isGoogleDriveEnabled = false;

    public static void setBackupPath(String path) {
        customBackupPath = path;
    }

    public static void setGoogleDrivePath(String path) {
        customGoogleDrivePath = path;
    }

    public static void setGoogleDriveEnabled(boolean enabled) {
        isGoogleDriveEnabled = enabled;
    }

    public static void performBackup() {
        File dbFile = new File(DB_NAME);
        if (!dbFile.exists())
            return;

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String backupFileName = "car_manager_backup_" + timestamp + ".zip";

        // 1. Backup to configured local path
        String backupPath = customBackupPath;
        if (backupPath == null || backupPath.isEmpty()) {
            backupPath = prefs.get("backup_path", PathService.getBackupsDir().getAbsolutePath());
        }

        if (backupPath != null && !backupPath.isEmpty()) {
            File backupDir = new File(backupPath);
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }
            createZipBackup(new File(backupDir, backupFileName));
            cleanupOldBackups(backupDir);
            System.out.println("Local backup completed to: " + backupPath);
        }

        // 2. Backup to Google Drive ONLY if enabled AND path is set
        String googleDrivePath = customGoogleDrivePath != null ? customGoogleDrivePath
                : prefs.get("google_drive_path", "");

        if (isGoogleDriveEnabled && !googleDrivePath.isEmpty()) {
            File googleDriveDir = new File(googleDrivePath);
            if (!googleDriveDir.exists()) {
                googleDriveDir.mkdirs();
            }
            createZipBackup(new File(googleDriveDir, backupFileName));
            cleanupOldBackups(googleDriveDir);
            System.out.println("Google Drive backup completed to: " + googleDrivePath);
        } else {
            System.out.println("Google Drive backup skipped (Enabled: " + isGoogleDriveEnabled + ", Path set: "
                    + !googleDrivePath.isEmpty() + ")");
        }
    }

    private static void cleanupOldBackups(File backupDir) {
        if (backupDir == null || !backupDir.exists() || !backupDir.isDirectory())
            return;

        // Get all backup zip files
        File[] files = backupDir
                .listFiles((dir, name) -> name.startsWith("car_manager_backup_") && name.endsWith(".zip"));

        if (files != null && files.length > 3) {
            // Sort by name (timestamp is in name, so alphabet order works)
            java.util.Arrays.sort(files, (f1, f2) -> f1.getName().compareTo(f2.getName()));

            // Delete oldest files (all except the last 3)
            int filesToDelete = files.length - 3;
            for (int i = 0; i < filesToDelete; i++) {
                if (files[i].delete()) {
                    System.out.println("Deleted old backup: " + files[i].getAbsolutePath());
                } else {
                    System.err.println("Failed to delete old backup: " + files[i].getAbsolutePath());
                }
            }
        }
    }

    private static void createZipBackup(File zipFile) {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
            // 1. Add database file
            File dbFile = new File(DB_NAME);
            if (dbFile.exists()) {
                addFileToZip(zos, dbFile, dbFile.getName());
            }

            // 2. Add CarFiles folder
            File carFilesDir = PathService.getCarFilesDir();
            if (carFilesDir.exists() && carFilesDir.isDirectory()) {
                addDirectoryToZip(zos, carFilesDir, "CarFiles");
            }

            // 3. Add IDs folder
            File idsDir = PathService.getIdsDir();
            if (idsDir.exists() && idsDir.isDirectory()) {
                addDirectoryToZip(zos, idsDir, "IDs");
            }

            System.out.println("Backup ZIP created successfully: " + zipFile.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to create ZIP backup: " + zipFile.getAbsolutePath() + ": " + e.getMessage());
        }
    }

    private static void addFileToZip(ZipOutputStream zos, File file, String zipEntryName) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            ZipEntry zipEntry = new ZipEntry(zipEntryName);
            zos.putNextEntry(zipEntry);

            byte[] buffer = new byte[8192];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, length);
            }
            zos.closeEntry();
        }
    }

    private static void addDirectoryToZip(ZipOutputStream zos, File directory, String parentPath) throws IOException {
        File[] files = directory.listFiles();
        if (files == null)
            return;

        for (File file : files) {
            String zipEntryName = parentPath + "/" + file.getName();
            if (file.isDirectory()) {
                // Recursively add subdirectory
                addDirectoryToZip(zos, file, zipEntryName);
            } else {
                // Add file
                addFileToZip(zos, file, zipEntryName);
            }
        }
    }

}
