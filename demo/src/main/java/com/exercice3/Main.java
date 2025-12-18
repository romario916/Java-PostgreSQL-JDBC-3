package com.exercice3;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        DataRetriever dr = new DataRetriever();

        try {
            // Test 1 : Récupérer l'équipe Real Madrid (id = 1) avec ses joueurs
            System.out.println("=== Test 1 : Équipe Real Madrid (id=1) ===");
            Team team = dr.findTeamById(1);
            if (team != null) {
                System.out.println(team);
                System.out.println("Joueurs dans l'équipe :");
                team.getPlayers().forEach(System.out::println);
            } else {
                System.out.println("Équipe non trouvée.");
            }

            // Test 2 : Pagination des joueurs (premiers 4)
            System.out.println("\n=== Test 2 : 4 premiers joueurs (page 1, size 4) ===");
            List<Player> players = dr.findPlayers(1, 4);
            players.forEach(System.out::println);

            System.out.println("\nTests terminés avec succès !");

        } catch (Exception e) {
            System.err.println("Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }
}