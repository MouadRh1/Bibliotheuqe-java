package com.bibliotheque.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String DB_URL = "jdbc:sqlite:bibliotheque.db";
    private static Connection connection = null;

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(DB_URL);
        }
        return connection;
    }

    public static void initializeDatabase() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {

            // Table Livres
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS livres (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    titre TEXT NOT NULL,
                    auteur TEXT NOT NULL,
                    isbn TEXT UNIQUE,
                    annee INTEGER,
                    quantite INTEGER DEFAULT 1,
                    quantite_disponible INTEGER DEFAULT 1
                )
            """);

            // Table Membres
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS membres (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nom TEXT NOT NULL,
                    prenom TEXT NOT NULL,
                    email TEXT UNIQUE,
                    telephone TEXT,
                    date_inscription TEXT DEFAULT (date('now'))
                )
            """);

            // Table Emprunts
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS emprunts (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    membre_id INTEGER NOT NULL,
                    livre_id INTEGER NOT NULL,
                    date_emprunt TEXT NOT NULL,
                    date_retour_prevue TEXT NOT NULL,
                    date_retour_reelle TEXT,
                    statut TEXT DEFAULT 'EN_COURS',
                    FOREIGN KEY (membre_id) REFERENCES membres(id),
                    FOREIGN KEY (livre_id) REFERENCES livres(id)
                )
            """);

            System.out.println("✅ Base de données initialisée avec succès.");

        } catch (SQLException e) {
            System.err.println("❌ Erreur initialisation BDD: " + e.getMessage());
        }
    }

    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}