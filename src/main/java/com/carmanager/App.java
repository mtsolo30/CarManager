package com.carmanager;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;

/**
 * JavaFX App
 */
public class App extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws IOException {
        // Load Fonts explicitly
        try {
            javafx.scene.text.Font regular = javafx.scene.text.Font
                    .loadFont(getClass().getResourceAsStream("/fonts/NotoNaskhArabic-Medium.ttf"), 14);
            javafx.scene.text.Font bold = javafx.scene.text.Font
                    .loadFont(getClass().getResourceAsStream("/fonts/NotoNaskhArabic-Bold.ttf"), 14);

            if (regular != null) {
                System.out.println("Loaded Font Family: " + regular.getFamily());
            } else {
                System.err.println("Failed to load Regular font (returned null)");
            }
        } catch (Exception e) {
            System.err.println("Failed to load fonts: " + e.getMessage());
            e.printStackTrace();
        }

        scene = new Scene(loadFXML("MainView"), 1000, 700);

        // Add CSS to scene
        scene.getStylesheets().add(getClass().getResource("/styles/styles.css").toExternalForm());

        stage.setScene(scene);
        stage.setTitle("برنامج إدارة السيارات");

        // Add Application Icon
        try {
            stage.getIcons().add(new javafx.scene.image.Image(getClass().getResourceAsStream("/images/app_icon.png")));
        } catch (Exception e) {
            System.err.println("Could not load app icon: " + e.getMessage());
        }

        stage.show();
    }

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("/fxml/" + fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        System.setProperty("prism.lcdtext", "false");
        System.setProperty("prism.text", "t2k");
        PrintStream console = null;
        PrintStream errors = null;

        try {
            console = new PrintStream(new File("console.txt"));
            errors = new PrintStream(new File("jvm_error.log"));
        } catch (Exception e) {
            System.out.println(e);

        }
        System.setOut(console);
        System.setErr(errors);

        launch();
    }
}
