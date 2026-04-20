package com.bibliotheque.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.bibliotheque.database.DatabaseConnection;
import com.bibliotheque.models.Emprunt;

public class EmpruntDAO {

    public List<Emprunt> getAll() {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = """
            SELECT e.*, m.nom || ' ' || m.prenom AS membre_nom, l.titre AS livre_titre
            FROM emprunts e
            JOIN membres m ON e.membre_id = m.id
            JOIN livres l ON e.livre_id = l.id
            ORDER BY e.date_emprunt DESC
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                emprunts.add(mapResultSet(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return emprunts;
    }

    public List<Emprunt> getEnCours() {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = """
            SELECT e.*, m.nom || ' ' || m.prenom AS membre_nom, l.titre AS livre_titre
            FROM emprunts e
            JOIN membres m ON e.membre_id = m.id
            JOIN livres l ON e.livre_id = l.id
            WHERE e.statut = 'EN_COURS'
            ORDER BY e.date_retour_prevue ASC
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                emprunts.add(mapResultSet(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return emprunts;
    }

    public boolean ajouter(Emprunt emprunt) {
        String sql = "INSERT INTO emprunts (membre_id, livre_id, date_emprunt, date_retour_prevue, statut) VALUES (?,?,?,?,?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, emprunt.getMembreId());
            ps.setInt(2, emprunt.getLivreId());
            ps.setString(3, emprunt.getDateEmprunt().toString());
            ps.setString(4, emprunt.getDateRetourPrevue().toString());
            ps.setString(5, "EN_COURS");
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean retournerLivre(int empruntId) {
        String sql = "UPDATE emprunts SET statut='RETOURNE', date_retour_reelle=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, LocalDate.now().toString());
            ps.setInt(2, empruntId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public int getLivreIdParEmprunt(int empruntId) {
        String sql = "SELECT livre_id FROM emprunts WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, empruntId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("livre_id");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    private Emprunt mapResultSet(ResultSet rs) throws SQLException {
        Emprunt e = new Emprunt();
        e.setId(rs.getInt("id"));
        e.setMembreId(rs.getInt("membre_id"));
        e.setLivreId(rs.getInt("livre_id"));
        e.setDateEmprunt(LocalDate.parse(rs.getString("date_emprunt")));
        e.setDateRetourPrevue(LocalDate.parse(rs.getString("date_retour_prevue")));
        String retourReelle = rs.getString("date_retour_reelle");
        if (retourReelle != null) e.setDateRetourReelle(LocalDate.parse(retourReelle));

        // Statut automatique : EN_RETARD ?
        String statut = rs.getString("statut");
        if ("EN_COURS".equals(statut) && e.getDateRetourPrevue().isBefore(LocalDate.now())) {
            statut = "EN_RETARD";
        }
        e.setStatut(statut);
        e.setMembreNom(rs.getString("membre_nom"));
        e.setLivreTitre(rs.getString("livre_titre"));
        return e;
    }
}