package com.bibliotheque.controllers;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.dao.LivreDAO;
import com.bibliotheque.dao.MembreDAO;
import com.bibliotheque.models.Emprunt;
import com.bibliotheque.models.Livre;
import com.bibliotheque.models.Membre;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

public class MainController implements Initializable {

    // ===================== LIVRES =====================
    @FXML private TableView<Livre> tableLivres;
    @FXML private TableColumn<Livre, Integer> colLivreId;
    @FXML private TableColumn<Livre, String> colLivreTitre;
    @FXML private TableColumn<Livre, String> colLivreAuteur;
    @FXML private TableColumn<Livre, String> colLivreIsbn;
    @FXML private TableColumn<Livre, Integer> colLivreAnnee;
    @FXML private TableColumn<Livre, Integer> colLivreQte;
    @FXML private TableColumn<Livre, Integer> colLivreQteDispo;
    @FXML private TextField searchLivre;
    @FXML private TextField tfTitre, tfAuteur, tfIsbn, tfAnnee, tfQuantite;

    // ===================== MEMBRES =====================
    @FXML private TableView<Membre> tableMembres;
    @FXML private TableColumn<Membre, Integer> colMembreId;
    @FXML private TableColumn<Membre, String> colMembreNom;
    @FXML private TableColumn<Membre, String> colMembrePrenom;
    @FXML private TableColumn<Membre, String> colMembreEmail;
    @FXML private TableColumn<Membre, String> colMembreTel;
    @FXML private TableColumn<Membre, String> colMembreDate;
    @FXML private TextField searchMembre;
    @FXML private TextField tfNom, tfPrenom, tfEmail, tfTel;

    // ===================== EMPRUNTS =====================
    @FXML private TableView<Emprunt> tableEmprunts;
    @FXML private TableColumn<Emprunt, Integer> colEmpruntId;
    @FXML private TableColumn<Emprunt, String> colEmpruntMembre;
    @FXML private TableColumn<Emprunt, String> colEmpruntLivre;
    @FXML private TableColumn<Emprunt, String> colEmpruntDate;
    @FXML private TableColumn<Emprunt, String> colEmpruntRetourPrevu;
    @FXML private TableColumn<Emprunt, String> colEmpruntStatut;
    @FXML private ComboBox<Membre> cbMembreEmprunt;
    @FXML private ComboBox<Livre> cbLivreEmprunt;
    @FXML private Label lblStatut;

    // DAOs
    private final LivreDAO livreDAO = new LivreDAO();
    private final MembreDAO membreDAO = new MembreDAO();
    private final EmpruntDAO empruntDAO = new EmpruntDAO();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        initTableLivres();
        initTableMembres();
        initTableEmprunts();
        chargerLivres();
        chargerMembres();
        chargerEmprunts();
    }

    // ==================== INIT TABLES ====================

    private void initTableLivres() {
        colLivreId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colLivreTitre.setCellValueFactory(new PropertyValueFactory<>("titre"));
        colLivreAuteur.setCellValueFactory(new PropertyValueFactory<>("auteur"));
        colLivreIsbn.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        colLivreAnnee.setCellValueFactory(new PropertyValueFactory<>("annee"));
        colLivreQte.setCellValueFactory(new PropertyValueFactory<>("quantite"));
        colLivreQteDispo.setCellValueFactory(new PropertyValueFactory<>("quantiteDisponible"));

        // Colorer les lignes selon disponibilité
        tableLivres.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Livre item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if (item.getQuantiteDisponible() == 0) {
                    setStyle("-fx-background-color: #ffcccc;");
                } else {
                    setStyle("");
                }
            }
        });

        // Sélection → remplir le formulaire
        tableLivres.getSelectionModel().selectedItemProperty().addListener((obs, old, livre) -> {
            if (livre != null) remplirFormLivre(livre);
        });
    }

    private void initTableMembres() {
        colMembreId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colMembreNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colMembrePrenom.setCellValueFactory(new PropertyValueFactory<>("prenom"));
        colMembreEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colMembreTel.setCellValueFactory(new PropertyValueFactory<>("telephone"));
        colMembreDate.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDateInscription() != null ? d.getValue().getDateInscription().toString() : ""
        ));

        tableMembres.getSelectionModel().selectedItemProperty().addListener((obs, old, membre) -> {
            if (membre != null) remplirFormMembre(membre);
        });
    }

    private void initTableEmprunts() {
        colEmpruntId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colEmpruntMembre.setCellValueFactory(new PropertyValueFactory<>("membreNom"));
        colEmpruntLivre.setCellValueFactory(new PropertyValueFactory<>("livreTitre"));
        colEmpruntDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDateEmprunt().toString()));
        colEmpruntRetourPrevu.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDateRetourPrevue().toString()));
        colEmpruntStatut.setCellValueFactory(new PropertyValueFactory<>("statut"));

        // Colorer selon statut
        tableEmprunts.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Emprunt item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else switch (item.getStatut()) {
                    case "EN_RETARD" -> setStyle("-fx-background-color: #ffcccc;");
                    case "RETOURNE" -> setStyle("-fx-background-color: #ccffcc;");
                    default -> setStyle("");
                }
            }
        });
    }

    // ==================== LIVRES ====================

    private void chargerLivres() {
        tableLivres.setItems(FXCollections.observableArrayList(livreDAO.getAll()));
    }

    @FXML
    private void onSearchLivre() {
        String mot = searchLivre.getText().trim();
        List<Livre> resultats = mot.isEmpty() ? livreDAO.getAll() : livreDAO.rechercher(mot);
        tableLivres.setItems(FXCollections.observableArrayList(resultats));
    }

    @FXML
    private void onAjouterLivre() {
        try {
            Livre l = new Livre(tfTitre.getText(), tfAuteur.getText(), tfIsbn.getText(),
                    Integer.parseInt(tfAnnee.getText()), Integer.parseInt(tfQuantite.getText()));
            if (livreDAO.ajouter(l)) {
                afficherStatut("✅ Livre ajouté avec succès.");
                viderFormLivre();
                chargerLivres();
                refreshComboLivres();
            }
        } catch (NumberFormatException e) {
            afficherStatut("❌ Année et quantité doivent être des nombres.");
        }
    }

    @FXML
    private void onModifierLivre() {
        Livre sel = tableLivres.getSelectionModel().getSelectedItem();
        if (sel == null) { afficherStatut("⚠️ Sélectionnez un livre."); return; }
        try {
            sel.setTitre(tfTitre.getText());
            sel.setAuteur(tfAuteur.getText());
            sel.setIsbn(tfIsbn.getText());
            sel.setAnnee(Integer.parseInt(tfAnnee.getText()));
            sel.setQuantite(Integer.parseInt(tfQuantite.getText()));
            if (livreDAO.modifier(sel)) {
                afficherStatut("✅ Livre modifié.");
                chargerLivres();
                refreshComboLivres();
            }
        } catch (NumberFormatException e) {
            afficherStatut("❌ Année et quantité doivent être des nombres.");
        }
    }

    @FXML
    private void onSupprimerLivre() {
        Livre sel = tableLivres.getSelectionModel().getSelectedItem();
        if (sel == null) { afficherStatut("⚠️ Sélectionnez un livre."); return; }
        if (confirmer("Supprimer " + sel.getTitre() + " ?")) {
            if (livreDAO.supprimer(sel.getId())) {
                afficherStatut("🗑️ Livre supprimé.");
                viderFormLivre();
                chargerLivres();
                refreshComboLivres();
            }
        }
    }

    private void remplirFormLivre(Livre l) {
        tfTitre.setText(l.getTitre());
        tfAuteur.setText(l.getAuteur());
        tfIsbn.setText(l.getIsbn());
        tfAnnee.setText(String.valueOf(l.getAnnee()));
        tfQuantite.setText(String.valueOf(l.getQuantite()));
    }

    private void viderFormLivre() {
        tfTitre.clear(); tfAuteur.clear(); tfIsbn.clear(); tfAnnee.clear(); tfQuantite.clear();
    }

    // ==================== MEMBRES ====================

    private void chargerMembres() {
        List<Membre> membres = membreDAO.getAll();
        tableMembres.setItems(FXCollections.observableArrayList(membres));
        cbMembreEmprunt.setItems(FXCollections.observableArrayList(membres));
    }

    @FXML
    private void onSearchMembre() {
        String mot = searchMembre.getText().trim();
        List<Membre> resultats = mot.isEmpty() ? membreDAO.getAll() : membreDAO.rechercher(mot);
        tableMembres.setItems(FXCollections.observableArrayList(resultats));
    }

    @FXML
    private void onAjouterMembre() {
        Membre m = new Membre(tfNom.getText(), tfPrenom.getText(), tfEmail.getText(), tfTel.getText());
        if (membreDAO.ajouter(m)) {
            afficherStatut("✅ Membre ajouté.");
            viderFormMembre();
            chargerMembres();
        }
    }

    @FXML
    private void onModifierMembre() {
        Membre sel = tableMembres.getSelectionModel().getSelectedItem();
        if (sel == null) { afficherStatut("⚠️ Sélectionnez un membre."); return; }
        sel.setNom(tfNom.getText());
        sel.setPrenom(tfPrenom.getText());
        sel.setEmail(tfEmail.getText());
        sel.setTelephone(tfTel.getText());
        if (membreDAO.modifier(sel)) {
            afficherStatut("✅ Membre modifié.");
            chargerMembres();
        }
    }

    @FXML
    private void onSupprimerMembre() {
        Membre sel = tableMembres.getSelectionModel().getSelectedItem();
        if (sel == null) { afficherStatut("⚠️ Sélectionnez un membre."); return; }
        if (confirmer("Supprimer " + sel.getNomComplet() + " ?")) {
            if (membreDAO.supprimer(sel.getId())) {
                afficherStatut("🗑️ Membre supprimé.");
                viderFormMembre();
                chargerMembres();
            }
        }
    }

    private void remplirFormMembre(Membre m) {
        tfNom.setText(m.getNom());
        tfPrenom.setText(m.getPrenom());
        tfEmail.setText(m.getEmail());
        tfTel.setText(m.getTelephone());
    }

    private void viderFormMembre() {
        tfNom.clear(); tfPrenom.clear(); tfEmail.clear(); tfTel.clear();
    }

    // ==================== EMPRUNTS ====================

    private void chargerEmprunts() {
        tableEmprunts.setItems(FXCollections.observableArrayList(empruntDAO.getAll()));
    }

    private void refreshComboLivres() {
        cbLivreEmprunt.setItems(FXCollections.observableArrayList(livreDAO.getAll()));
    }

    @FXML
    private void onEmprunter() {
        Membre membre = cbMembreEmprunt.getValue();
        Livre livre = cbLivreEmprunt.getValue();
        if (membre == null || livre == null) { afficherStatut("⚠️ Sélectionnez un membre et un livre."); return; }
        if (livre.getQuantiteDisponible() <= 0) { afficherStatut("❌ Livre non disponible."); return; }
        Emprunt emprunt = new Emprunt(membre.getId(), livre.getId());
        if (empruntDAO.ajouter(emprunt)) {
            livreDAO.mettreAJourDisponibilite(livre.getId(), -1);
            afficherStatut("✅ Emprunt enregistré (retour prévu dans 14 jours).");
            chargerEmprunts();
            chargerLivres();
            refreshComboLivres();
        }
    }

    @FXML
    private void onRetourner() {
        Emprunt sel = tableEmprunts.getSelectionModel().getSelectedItem();
        if (sel == null) { afficherStatut("⚠️ Sélectionnez un emprunt."); return; }
        if ("RETOURNE".equals(sel.getStatut())) { afficherStatut("ℹ️ Ce livre est déjà retourné."); return; }
        if (empruntDAO.retournerLivre(sel.getId())) {
            int livreId = empruntDAO.getLivreIdParEmprunt(sel.getId());
            if (livreId > 0) livreDAO.mettreAJourDisponibilite(livreId, 1);
            afficherStatut("✅ Retour enregistré.");
            chargerEmprunts();
            chargerLivres();
            refreshComboLivres();
        }
    }

    // ==================== UTILS ====================

    private void afficherStatut(String message) {
        if (lblStatut != null) lblStatut.setText(message);
    }

    private boolean confirmer(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirmation");
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.YES;
    }
}