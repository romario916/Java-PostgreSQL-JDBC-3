package com.exercice3;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

    
    private  final String URL = "jdbc:postgresql://localhost:5432/mini_football_db";
    private  final String USERNAME = "mini_football_db_manager";
    private  final String PASSWORD = "123456";

    public Connection getConnection() throws Exception {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }
}