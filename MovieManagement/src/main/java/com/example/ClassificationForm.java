package com.example;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.sql.*;
import java.time.LocalDate;

public class ClassificationForm {

    private TableView<Classification> table = new TableView<>();
    // ID yazmak yerine isimleri seçeceğimiz listeler (Madde 5 Bonus)
    private ComboBox<String> cbMovies = new ComboBox<>();
    private ComboBox<String> cbCategories = new ComboBox<>();
    // Elle tarih yazmak yerine takvimden seçim (Hata Yönetimi)
    private DatePicker dpDate = new DatePicker(LocalDate.now());

    public void show() {
        Stage stage = new Stage();
        stage.setTitle("Film-Kategori Eşleştirme (BONUS)");

        // Tablo Sütunları
        TableColumn<Classification, Integer> colMovieId = new TableColumn<>("Film ID");
        colMovieId.setCellValueFactory(new PropertyValueFactory<>("movieId"));

        TableColumn<Classification, Integer> colCatId = new TableColumn<>("Kategori ID");
        colCatId.setCellValueFactory(new PropertyValueFactory<>("categoryId"));

        TableColumn<Classification, String> colDate = new TableColumn<>("Tarih");
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));

        table.getColumns().addAll(colMovieId, colCatId, colDate);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        loadComboBoxData(); // Veritabanından filmleri ve kategorileri çeker

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(8); form.setPadding(new Insets(10));

        form.add(new Label("Film Seçiniz:"), 0, 0);       form.add(cbMovies, 1, 0);
        form.add(new Label("Kategori Seçiniz:"), 0, 1);    form.add(cbCategories, 1, 1);
        form.add(new Label("Eşleştirme Tarihi:"), 0, 2);   form.add(dpDate, 1, 2);

        Button btnFetch  = new Button("Listeyi Yenile");
        Button btnSave   = new Button("Eşleştirmeyi Kaydet");
        Button btnDelete = new Button("Seçiliyi Sil");
        Button btnClose  = new Button("Kapat");

        btnFetch.setOnAction(e -> fetchClassifications());
        btnSave.setOnAction(e -> saveClassification());
        btnDelete.setOnAction(e -> deleteClassification());
        btnClose.setOnAction(e -> stage.close());

        HBox buttons = new HBox(10, btnFetch, btnSave, btnDelete, btnClose);
        buttons.setPadding(new Insets(10));

        VBox root = new VBox(10, table, form, buttons);
        root.setPadding(new Insets(10));

        stage.setScene(new Scene(root, 500, 450));
        stage.show();
    }

    private void loadComboBoxData() {
        try (Connection con = DBConnection.getConnection()) {
            // Filmleri yükle (ID ve Başlık)
            ResultSet rsM = con.createStatement().executeQuery("SELECT id, title FROM movies");
            while (rsM.next()) {
                cbMovies.getItems().add(rsM.getInt("id") + " - " + rsM.getString("title"));
            }
            // Kategorileri yükle (ID ve İsim)
            ResultSet rsC = con.createStatement().executeQuery("SELECT id, name FROM categories");
            while (rsC.next()) {
                cbCategories.getItems().add(rsC.getInt("id") + " - " + rsC.getString("name"));
            }
        } catch (SQLException e) {
            showAlert("Yükleme Hatası", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void fetchClassifications() {
        ObservableList<Classification> list = FXCollections.observableArrayList();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM classifications")) {
            while (rs.next()) {
                list.add(new Classification(rs.getInt("movie_id"), rs.getInt("category_id"), rs.getString("date")));
            }
            table.setItems(list);
        } catch (SQLException e) {
            showAlert("Fetch Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void saveClassification() {
        if (cbMovies.getValue() == null || cbCategories.getValue() == null) {
            showAlert("Uyarı", "Lütfen bir film ve kategori seçin!", Alert.AlertType.WARNING);
            return;
        }

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO classifications (movie_id, category_id, date) VALUES (?,?,?)")) {

            // "1 - Inception" metninden sadece 1 rakamını alıyoruz
            int mId = Integer.parseInt(cbMovies.getValue().split(" - ")[0]);
            int cId = Integer.parseInt(cbCategories.getValue().split(" - ")[0]);

            ps.setInt(1, mId);
            ps.setInt(2, cId);
            ps.setDate(3, java.sql.Date.valueOf(dpDate.getValue()));
            ps.executeUpdate();

            fetchClassifications();
            showAlert("Başarılı", "Eşleştirme kaydedildi!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            showAlert("Kayıt Hatası", "Bu film zaten bu kategoriye eklenmiş olabilir!\n" + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void deleteClassification() {
        Classification selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Hata", "Lütfen tablodan silmek istediğiniz satırı seçin!", Alert.AlertType.WARNING);
            return;
        }

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM classifications WHERE movie_id=? AND category_id=?")) {
            ps.setInt(1, selected.getMovieId());
            ps.setInt(2, selected.getCategoryId());
            ps.executeUpdate();
            fetchClassifications();
            showAlert("Başarılı", "Eşleştirme silindi!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            showAlert("Silme Hatası", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    public static class Classification {
        private int movieId, categoryId;
        private String date;
        public Classification(int movieId, int categoryId, String date) {
            this.movieId = movieId; this.categoryId = categoryId; this.date = date;
        }
        public int getMovieId() { return movieId; }
        public int getCategoryId() { return categoryId; }
        public String getDate() { return date; }
    }
}