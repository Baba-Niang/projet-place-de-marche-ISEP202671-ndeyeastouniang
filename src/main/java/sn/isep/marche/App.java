package sn.isep.marche;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Label message = new Label("Place de marché : le projet démarre !");
        Scene scene = new Scene(new StackPane(message), 500, 300); // contenu, largeur, hauteur
        stage.setTitle("Place de marché multi-vendeurs");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}