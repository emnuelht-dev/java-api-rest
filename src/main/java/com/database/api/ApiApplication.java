package com.database.api;

import difflib.Delta;
import difflib.DiffUtils;
import difflib.Patch;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

@SpringBootApplication
public class ApiApplication {
	public static void main(String[] args) {
        try {
            GenerateEntity.run();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
//        SpringApplication.run(ApiApplication.class, args);


//        try {
//            String v1 = new String(Files.readAllBytes(Paths.get("src/main/resources/dbs/arquivo_v3.sql")));
//            String v2 = new String(Files.readAllBytes(Paths.get("src/main/resources/dbs/arquivo_v4.sql")));
//
//            List<String> v1Lines = List.of(v1.split("\n"));
//            List<String> v2Lines = List.of(v2.split("\n"));
//
//            Patch<String> patch = DiffUtils.diff(v1Lines, v2Lines);
//
//            // Exibe as diferenças
//            printDifferences(patch);
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
    }
}
