package com.database.api;

import com.google.gson.JsonObject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class ConfigSQL {
    public JsonObject execSql(File file) {
        String url = "jdbc:mysql://168.231.90.250:3306/api_rest_java";
        String user = "root";
        String password = "rootpassword";

        JsonObject response = new JsonObject();

        try {
            String sql = Files.readString(file.toPath());
            String[] commands = sql.split(";");

            try (Connection connection = DriverManager.getConnection(url, user, password);
                 Statement statement = connection.createStatement()) {

                for (String command : commands) {
                    command = command.trim();
                    if (!command.isEmpty()) {
                        statement.executeUpdate(command + ";");
                    }
                }

                response.addProperty("success", true);
            } catch (Exception e) {
                response.addProperty("success", false);
                response.addProperty("error", "Erro ao executar a conexao SQL");
                response.addProperty("exception", e.toString());
            }
        } catch (IOException e) {
            response.addProperty("success", false);
            response.addProperty("error", "Erro ao ler o arquivo");
            response.addProperty("exception", e.toString());
        }
        return response;
    }
}
