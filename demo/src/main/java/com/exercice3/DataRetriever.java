package com.exercice3;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DataRetriever {

    private final DBConnection dbConnection;

    public DataRetriever() {
        this.dbConnection = new DBConnection();
    }

    // a) findTeamById avec .close() explicites
    public Team findTeamById(Integer id) throws Exception {
        if (id == null) return null;

        Connection conn = null;
        PreparedStatement psTeam = null;
        PreparedStatement psPlayers = null;
        ResultSet rs = null;
        Team team = null;

        try {
            conn = dbConnection.getConnection();

            // Récupérer l'équipe
            String teamSql = "SELECT id, name, continent FROM Team WHERE id = ?";
            psTeam = conn.prepareStatement(teamSql);
            psTeam.setInt(1, id);
            rs = psTeam.executeQuery();

            if (rs.next()) {
                team = new Team();
                team.setId(rs.getInt("id"));
                team.setName(rs.getString("name"));
                team.setContinent(ContinentEnum.valueOf(rs.getString("continent")));
            } else {
                return null;
            }

            // Fermer le premier ResultSet et PreparedStatement avant réutilisation
            rs.close();
            psTeam.close();

            // Récupérer les joueurs
            String playersSql = "SELECT id, name, age, position FROM Player WHERE id_team = ?";
            psPlayers = conn.prepareStatement(playersSql);
            psPlayers.setInt(1, id);
            rs = psPlayers.executeQuery();

            while (rs.next()) {
                Player player = new Player();
                player.setId(rs.getInt("id"));
                player.setName(rs.getString("name"));
                player.setAge(rs.getInt("age"));
                player.setPosition(PlayerPositionEnum.valueOf(rs.getString("position")));
                player.setTeam(team);
                team.addPlayer(player);
            }

        } finally {
            // Fermeture explicite de tout
            if (rs != null) try { rs.close(); } catch (Exception e) {}
            if (psTeam != null) try { psTeam.close(); } catch (Exception e) {}
            if (psPlayers != null) try { psPlayers.close(); } catch (Exception e) {}
            if (conn != null) try { conn.close(); } catch (Exception e) {}
        }
        return team;
    }

    // b) findPlayers avec .close() explicites
    public List<Player> findPlayers(int page, int size) throws Exception {
        List<Player> players = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = dbConnection.getConnection();
            String sql = """
                SELECT p.id, p.name, p.age, p.position, t.id AS team_id, t.name AS team_name, t.continent
                FROM Player p
                LEFT JOIN Team t ON p.id_team = t.id
                ORDER BY p.id
                LIMIT ? OFFSET ?
                """;

            ps = conn.prepareStatement(sql);
            ps.setInt(1, size);
            ps.setInt(2, (page - 1) * size);
            rs = ps.executeQuery();

            while (rs.next()) {
                Team team = null;
                if (rs.getObject("team_id") != null) {
                    team = new Team();
                    team.setId(rs.getInt("team_id"));
                    team.setName(rs.getString("team_name"));
                    team.setContinent(ContinentEnum.valueOf(rs.getString("continent")));
                }

                Player player = new Player();
                player.setId(rs.getInt("id"));
                player.setName(rs.getString("name"));
                player.setAge(rs.getInt("age"));
                player.setPosition(PlayerPositionEnum.valueOf(rs.getString("position")));
                player.setTeam(team);

                players.add(player);
            }

        } finally {
            if (rs != null) try { rs.close(); } catch (Exception e) {}
            if (ps != null) try { ps.close(); } catch (Exception e) {}
            if (conn != null) try { conn.close(); } catch (Exception e) {}
        }
        return players;
    }

    // c) createPlayers avec transaction et .close() explicites
    public List<Player> createPlayers(List<Player> newPlayers) throws Exception {
        if (newPlayers == null || newPlayers.isEmpty()) return new ArrayList<>();

        Connection conn = null;
        PreparedStatement psCheck = null;
        PreparedStatement psInsert = null;
        ResultSet rs = null;
        ResultSet generated = null;

        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false);

            String checkSql = "SELECT 1 FROM Player WHERE name = ? AND age = ? AND position = ?";
            String insertSql = "INSERT INTO Player (name, age, position, id_team) VALUES (?, ?, ?, ?) RETURNING id";

            psCheck = conn.prepareStatement(checkSql);

            // Vérification doublons
            for (Player p : newPlayers) {
                psCheck.setString(1, p.getName());
                psCheck.setInt(2, p.getAge());
                psCheck.setString(3, p.getPosition().name());
                rs = psCheck.executeQuery();
                if (rs.next()) {
                    throw new IllegalArgumentException("Joueur déjà existant : " + p.getName());
                }
                rs.close();
            }

            psCheck.close();
            psInsert = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);

            // Insertion
            for (Player p : newPlayers) {
                psInsert.setString(1, p.getName());
                psInsert.setInt(2, p.getAge());
                psInsert.setString(3, p.getPosition().name());
                if (p.getTeam() != null && p.getTeam().getId() > 0) {
                    psInsert.setInt(4, p.getTeam().getId());
                } else {
                    psInsert.setNull(4, Types.INTEGER);
                }
                psInsert.executeUpdate();

                generated = psInsert.getGeneratedKeys();
                if (generated.next()) {
                    p.setId(generated.getInt(1));
                }
                generated.close();
            }

            conn.commit();
            return newPlayers;

        } catch (Exception e) {
            if (conn != null) conn.rollback();
            throw new RuntimeException("Erreur création joueurs – rollback effectué : " + e.getMessage(), e);
        } finally {
            if (generated != null) try { generated.close(); } catch (Exception e) {}
            if (rs != null) try { rs.close(); } catch (Exception e) {}
            if (psCheck != null) try { psCheck.close(); } catch (Exception e) {}
            if (psInsert != null) try { psInsert.close(); } catch (Exception e) {}
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    // d) saveTeam avec .close() explicites
    public Team saveTeam(Team teamToSave) throws Exception {
        if (teamToSave == null) throw new IllegalArgumentException("Team nulle");

        Connection conn = null;
        PreparedStatement psExists = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        ResultSet generated = null;

        try {
            conn = dbConnection.getConnection();

            String existsSql = "SELECT 1 FROM Team WHERE id = ?";
            String insertSql = "INSERT INTO Team (name, continent) VALUES (?, ?) RETURNING id";
            String updateSql = "UPDATE Team SET name = ?, continent = ? WHERE id = ?";

            boolean exists = false;
            if (teamToSave.getId() > 0) {
                psExists = conn.prepareStatement(existsSql);
                psExists.setInt(1, teamToSave.getId());
                rs = psExists.executeQuery();
                exists = rs.next();
                rs.close();
                psExists.close();
            }

            if (exists) {
                ps = conn.prepareStatement(updateSql);
                ps.setString(1, teamToSave.getName());
                ps.setString(2, teamToSave.getContinent().name());
                ps.setInt(3, teamToSave.getId());
                ps.executeUpdate();
            } else {
                ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, teamToSave.getName());
                ps.setString(2, teamToSave.getContinent().name());
                ps.executeUpdate();

                generated = ps.getGeneratedKeys();
                if (generated.next()) {
                    teamToSave.setId(generated.getInt(1));
                }
                generated.close();
            }

            return teamToSave;

        } finally {
            if (generated != null) try { generated.close(); } catch (Exception e) {}
            if (rs != null) try { rs.close(); } catch (Exception e) {}
            if (psExists != null) try { psExists.close(); } catch (Exception e) {}
            if (ps != null) try { ps.close(); } catch (Exception e) {}
            if (conn != null) try { conn.close(); } catch (Exception e) {}
        }
    }
}