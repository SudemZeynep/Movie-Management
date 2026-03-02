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

public class MovieForm {

    private TableView<Movie> table = new TableView<>();
    private TextField tfId = new TextField();
    private TextField tfTitle = new TextField();
    private TextField tfDirector = new TextField();
    private TextField tfYear = new TextField();
    private TextField tfCatId = new TextField();

    public void show() {
        Stage stage = new Stage();
        stage.setTitle("Movie Management");

        // Tablo sütunları
        TableColumn<Movie, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));

        TableColumn<Movie, String> colTitle = new TableColumn<>("Title");
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));

        TableColumn<Movie, String> colDirector = new TableColumn<>("Director");
        colDirector.setCellValueFactory(new PropertyValueFactory<>("director"));

        TableColumn<Movie, Integer> colYear = new TableColumn<>("Year");
        colYear.setCellValueFactory(new PropertyValueFactory<>("year"));

        TableColumn<Movie, Integer> colCatId = new TableColumn<>("Cat ID");
        colCatId.setCellValueFactory(new PropertyValueFactory<>("catId"));

        table.getColumns().addAll(colId, colTitle, colDirector, colYear, colCatId);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Tabloya tıklayınca alanları doldur
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                tfId.setText(String.valueOf(newVal.getId()));
                tfTitle.setText(newVal.getTitle());
                tfDirector.setText(newVal.getDirector());
                tfYear.setText(String.valueOf(newVal.getYear()));
                tfCatId.setText(String.valueOf(newVal.getCatId()));
            }
        });

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(8); form.setPadding(new Insets(10));

        form.add(new Label("ID:"), 0, 0);       form.add(tfId, 1, 0);
        form.add(new Label("Title:"), 0, 1);    form.add(tfTitle, 1, 1);
        form.add(new Label("Director:"), 0, 2); form.add(tfDirector, 1, 2);
        form.add(new Label("Year:"), 0, 3);     form.add(tfYear, 1, 3);
        form.add(new Label("Cat ID:"), 0, 4);   form.add(tfCatId, 1, 4);

        Button btnFetch  = new Button("Fetch");
        Button btnSave   = new Button("Save");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClose  = new Button("Close");

        btnFetch.setOnAction(e -> fetchMovies());
        btnSave.setOnAction(e -> saveMovie());
        btnUpdate.setOnAction(e -> updateMovie());
        btnDelete.setOnAction(e -> deleteMovie());
        btnClose.setOnAction(e -> stage.close());

        HBox buttons = new HBox(10, btnFetch, btnSave, btnUpdate, btnDelete, btnClose);
        buttons.setPadding(new Insets(10));

        VBox root = new VBox(10, table, form, buttons);
        root.setPadding(new Insets(10));

        stage.setScene(new Scene(root, 600, 500));
        stage.show();
    }

    private void fetchMovies() {
        ObservableList<Movie> list = FXCollections.observableArrayList();
        String query;
        if (tfId.getText().isEmpty()) {
            query = "SELECT * FROM movies ORDER BY id";
        } else {
            query = "SELECT * FROM movies WHERE id = " + tfId.getText();
        }
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                list.add(new Movie(rs.getInt("id"), rs.getString("title"), rs.getString("director"), rs.getInt("year"), rs.getInt("cat_id")));
            }
            table.setItems(list);
        } catch (SQLException e) {
            showAlert("Fetch Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void saveMovie() {
        //  Boş alan ve Sayı kontrolü
        if (isInputInvalid()) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO movies (id, title, director, year, cat_id) VALUES (?,?,?,?,?)")) {
            ps.setInt(1, Integer.parseInt(tfId.getText()));
            ps.setString(2, tfTitle.getText());
            ps.setString(3, tfDirector.getText());
            ps.setInt(4, Integer.parseInt(tfYear.getText()));
            ps.setInt(5, Integer.parseInt(tfCatId.getText()));
            ps.executeUpdate();
            fetchMovies();
            clearFields();
            showAlert("Success", "Movie saved successfully!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            showAlert("Save Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void updateMovie() {
        if (isInputInvalid()) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE movies SET title=?, director=?, year=?, cat_id=? WHERE id=?")) {
            ps.setString(1, tfTitle.getText());
            ps.setString(2, tfDirector.getText());
            ps.setInt(3, Integer.parseInt(tfYear.getText()));
            ps.setInt(4, Integer.parseInt(tfCatId.getText()));
            ps.setInt(5, Integer.parseInt(tfId.getText()));
            ps.executeUpdate();
            fetchMovies();
            clearFields();
            showAlert("Success", "Movie updated successfully!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            showAlert("Update Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void deleteMovie() {
        if (tfId.getText().isEmpty()) {
            showAlert("Giriş Hatası", "Lütfen silinecek ID girin.", Alert.AlertType.WARNING);
            return;
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM movies WHERE id=?")) {
            ps.setInt(1, Integer.parseInt(tfId.getText()));

            int affectedRows = ps.executeUpdate(); // Kaç satır silindiğini tutar

            if (affectedRows > 0) {
                fetchMovies();
                clearFields();
                showAlert("Başarılı", "Film başarıyla silindi!", Alert.AlertType.INFORMATION);
            } else {
                showAlert("Hata", "Bu ID'ye sahip bir film bulunamadı!", Alert.AlertType.WARNING);
            }
        } catch (SQLException e) {
            if (e.getMessage().toLowerCase().contains("foreign key") || e.getMessage().contains("violates")) {
                showAlert("Silme Engellendi",
                          "Bu film 'Classifications' tablosunda bir kategoriyle eşleşmiş durumda. " +
                                "Önce o tablodaki eşleşmeyi silmeniz gerekiyor.",
                        Alert.AlertType.WARNING);
            } else {
                showAlert("Veritabanı Hatası", e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }
    // MADDE 4: Hata Yönetimi İçin Kontrol Metodu
    private boolean isInputInvalid() {
        if (tfId.getText().isEmpty() || tfTitle.getText().isEmpty() || tfDirector.getText().isEmpty() || tfYear.getText().isEmpty() || tfCatId.getText().isEmpty()) {
            showAlert("Input Error", "All fields must be filled!", Alert.AlertType.WARNING);
            return true;
        }
        try {
            Integer.parseInt(tfId.getText());
            Integer.parseInt(tfYear.getText());
            Integer.parseInt(tfCatId.getText());
        } catch (NumberFormatException e) {
            showAlert("Input Error", "ID, Year and Cat ID must be numbers!", Alert.AlertType.WARNING);
            return true;
        }
        return false;
    }

    private void clearFields() {
        tfId.clear(); tfTitle.clear(); tfDirector.clear(); tfYear.clear(); tfCatId.clear();
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    public static class Movie {
        private int id, year, catId;
        private String title, director;
        public Movie(int id, String title, String director, int year, int catId) {
            this.id = id; this.title = title; this.director = director; this.year = year; this.catId = catId;
        }
        public int getId() { return id; }
        public String getTitle() { return title; }
        public String getDirector() { return director; }
        public int getYear() { return year; }
        public int getCatId() { return catId; }
    }
}