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

public class CategoryForm {

    private TableView<Category> table = new TableView<>();
    private TextField tfId   = new TextField();
    private TextField tfName = new TextField();

    public void show() {
        Stage stage = new Stage();
        stage.setTitle("Categories");

        TableColumn<Category, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));

        TableColumn<Category, String> colName = new TableColumn<>("Name");
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));

        table.getColumns().addAll(colId, colName);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                tfId.setText(String.valueOf(newVal.getId()));
                tfName.setText(newVal.getName());
            }
        });

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(8); form.setPadding(new Insets(10));
        form.add(new Label("ID:"), 0, 0); form.add(tfId, 1, 0);
        form.add(new Label("Name:"), 0, 1); form.add(tfName, 1, 1);

        Button btnFetch  = new Button("Fetch");
        Button btnSave   = new Button("Save");
        Button btnUpdate = new Button("Update");
        Button btnDelete = new Button("Delete");
        Button btnClose  = new Button("Close");

        btnFetch.setOnAction(e -> fetchCategories());
        btnSave.setOnAction(e -> saveCategory());
        btnUpdate.setOnAction(e -> updateCategory());
        btnDelete.setOnAction(e -> deleteCategory());
        btnClose.setOnAction(e -> stage.close());

        HBox buttons = new HBox(10, btnFetch, btnSave, btnUpdate, btnDelete, btnClose);
        buttons.setPadding(new Insets(10));

        VBox root = new VBox(10, table, form, buttons);
        root.setPadding(new Insets(10));

        stage.setScene(new Scene(root, 400, 400));
        stage.show();
    }

    private void fetchCategories() {
        ObservableList<Category> list = FXCollections.observableArrayList();
        String query;
        if (tfId.getText().isEmpty()) {
            query = "SELECT * FROM categories";
        } else {
            query = "SELECT * FROM categories WHERE id = " + tfId.getText();
        }
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                list.add(new Category(rs.getInt("id"), rs.getString("name")));
            }
            table.setItems(list);
        } catch (SQLException e) {
            showAlert("Fetch Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void saveCategory() {
        if (isInputInvalid()) return; // Madde 4 kontrolü

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO categories (id, name) VALUES (?, ?)")) {
            ps.setInt(1, Integer.parseInt(tfId.getText()));
            ps.setString(2, tfName.getText());
            ps.executeUpdate();
            fetchCategories();
            clearFields();
            showAlert("Başarılı", "Kategori eklendi!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            showAlert("Save Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void updateCategory() {
        if (isInputInvalid()) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE categories SET name=? WHERE id=?")) {
            ps.setString(1, tfName.getText());
            ps.setInt(2, Integer.parseInt(tfId.getText()));
            ps.executeUpdate();
            fetchCategories();
            clearFields();
            showAlert("Başarılı", "Kategori güncellendi!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            showAlert("Update Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void deleteCategory() {
        if (tfId.getText().isEmpty()) {
            showAlert("Hata", "Lütfen silinecek ID girin!", Alert.AlertType.WARNING);
            return;
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM categories WHERE id=?")) {
            ps.setInt(1, Integer.parseInt(tfId.getText()));
            ps.executeUpdate();
            fetchCategories();
            clearFields();
            showAlert("Başarılı", "Kategori silindi!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            showAlert("Delete Error", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    //  Hata Yönetimi Metodu
    private boolean isInputInvalid() {
        if (tfId.getText().isEmpty() || tfName.getText().isEmpty()) {
            showAlert("Eksik Veri", "ID ve Name alanları boş olamaz!", Alert.AlertType.WARNING);
            return true;
        }
        try {
            Integer.parseInt(tfId.getText());
        } catch (NumberFormatException e) {
            showAlert("Format Hatası", "ID sadece sayı olmalıdır!", Alert.AlertType.WARNING);
            return true;
        }
        return false;
    }

    private void clearFields() {
        tfId.clear(); tfName.clear();
    }

    // showAlert metodu
    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    public static class Category {
        private int id;
        private String name;
        public Category(int id, String name) { this.id = id; this.name = name; }
        public int getId() { return id; }
        public String getName() { return name; }
    }
}