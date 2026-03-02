package com.example;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Film Yönetim Sistemi");

        // Formları açacak butonlar
        Button btnMovies     = new Button("Filmleri Yönet");
        Button btnCategories = new Button("Kategorileri Yönet");
        Button btnClassify   = new Button("Film-Kategori Eşleştir");

        // Buton tıklama olayları
        btnMovies.setOnAction(e -> new MovieForm().show());
        btnCategories.setOnAction(e -> new CategoryForm().show());
        btnClassify.setOnAction(e -> new ClassificationForm().show());

        // Tasarımı oluştur
        VBox layout = new VBox(15, btnMovies, btnCategories, btnClassify);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-alignment: center;");

        primaryStage.setScene(new Scene(layout, 300, 200));
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}