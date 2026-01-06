package com.carmanager.services;

import java.io.File;

public class PathService {

    // Get the base directory (where the app code/JAR is located)
    private static final String BASE_DIR;

    static {
        String path = System.getProperty("user.dir");
        try {
            java.net.URL url = PathService.class.getProtectionDomain().getCodeSource().getLocation();
            File codeFile = new File(url.toURI());

            // If running from target/classes or target, navigate to project root
            File dir = codeFile.getParentFile();
            if (dir != null && dir.getName().equals("classes"))
                dir = dir.getParentFile();
            if (dir != null && dir.getName().equals("target"))
                dir = dir.getParentFile();

            if (dir != null) {
                path = dir.getAbsolutePath();
            }
        } catch (Exception e) {
            System.err.println("PathService: Fallback to user.dir - " + e.getMessage());
        }
        BASE_DIR = path;
        System.out.println("PathService: Application Home set to: " + BASE_DIR);
    }

    public static String getDbPath() {
        return new File(BASE_DIR, "car_manager.db").getAbsolutePath();
    }

    public static File getCarFilesDir() {
        File dir = new File(BASE_DIR, "CarFiles");
        if (!dir.exists())
            dir.mkdirs();
        return dir;
    }

    public static File getIdsDir() {
        File dir = new File(BASE_DIR, "IDs");
        if (!dir.exists())
            dir.mkdirs();
        return dir;
    }

    public static File getBackupsDir() {
        return new File(BASE_DIR, "Backups");
    }

    public static String getDbUrl() {
        return "jdbc:sqlite:" + getDbPath();
    }
}
