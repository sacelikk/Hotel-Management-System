package org.apache.maven.archetypes.hotelflow;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.maven.archetypes.hotelflow.Util.ActivityLogger;
import org.apache.maven.archetypes.hotelflow.Util.HibernateUtil;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        ActivityLogger.logInfo("APP_START", "Launching HotelFlow Desktop Information System...");
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1100, 700);
        stage.setTitle("HotelFlow - Management System");
        stage.setScene(scene);

        // Pencereyi ekranı kaplayacak şekilde açar
        stage.setMaximized(true);

        stage.show();
    }

    @Override
    public void stop() {
        ActivityLogger.logInfo("APP_STOP", "Shutting down HotelFlow application.");
        HibernateUtil.shutdown();
    }
}
