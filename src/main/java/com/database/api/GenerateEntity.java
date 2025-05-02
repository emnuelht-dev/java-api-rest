package com.database.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import difflib.Delta;
import difflib.DiffUtils;
import difflib.Patch;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GenerateEntity {
    public static void run() throws Exception {
        Integer integer = (Integer) httpResponse()[0];
        String body = (String) httpResponse()[1];
        String modification = (String) httpResponse()[2];

        validateData(modification, body);

//        if (integer == 200) {
////          Instanciando o ObjectMapper, para que possamos ler o arquivo.json
//            ObjectMapper mapper = new ObjectMapper();
////          Lendo o arquivo json
//            JsonNode jsonNode = mapper.readTree(body);
////          Criar o arquivo.java e escrever as informações do json
//            createFileWriter(jsonNode);
//        } else {
//            System.out.println("Ocorreu um error ao receber o json");
//        }
    }

    private static void createFileWriter(JsonNode jsonNode) {
//      Este file é a pasta atual que estamos
        File current = new File("src/main/java/com/database/api/");

        Iterator<String> itJson = jsonNode.fieldNames();
//      Percorrendo o json
        while (itJson.hasNext()) {
//          Recebendo as keys(key:{}) do json, acessando o nome da table
            String keyTable = itJson.next();

//          Criando o arquivo.java com o nome da key, exemplo: usuario.java
            File file = new File(current, keyTable + ".java");

            try {
//              Agora instanciamos o BufferedWriter, para poder criar o arquivo e também dar o poder de escrever algo no arquivo
                BufferedWriter fileWriter = new BufferedWriter(new FileWriter(file));

                fileWriter.write("package com.database.api;");
                fileWriter.newLine();
                fileWriter.newLine();
                fileWriter.write("import jakarta.persistence.*;");
                fileWriter.newLine();
                fileWriter.write("import java.security.Timestamp;");
                fileWriter.newLine();
                fileWriter.newLine();
                fileWriter.write("@Entity");
                fileWriter.newLine();
                fileWriter.write("@Table(name = \"" + keyTable + "\")");
                fileWriter.newLine();
                fileWriter.write("public class " + keyTable + "{");
                fileWriter.newLine();
                fileWriter.write("@Id");
                fileWriter.newLine();
                fileWriter.write("@GeneratedValue(strategy = GenerationType.IDENTITY)");
                fileWriter.newLine();
                fileWriter.write("private Long id;");
                fileWriter.newLine();

//              Criando o iterator para conseguir percorrer o os items da key atual
                Iterator<String> itTable = jsonNode.get(keyTable).fieldNames();
//              Percorrendo os items da keyTable, exemplo seria o usuario, para criar as variaveis
                while (itTable.hasNext()) {
//                  Recebendo o nome das keys das keys(key: {key: {}}) do json, agora estamos acessando o nome das colunas
                    String keyItemTable = itTable.next();
//                  Recebendo o type e o length das colunas
                    String keyItemTableType = jsonNode.get(keyTable).get(keyItemTable).has("type") ? jsonNode.get(keyTable).get(keyItemTable).get("type").asText() : null;
                    String keyItemTableLength = jsonNode.get(keyTable).get(keyItemTable).has("length") ? jsonNode.get(keyTable).get(keyItemTable).get("length").asText() : null;

                    if (keyItemTableType != null) {
                        String response = getOptions(keyItemTableType, keyItemTableLength);
                        fileWriter.write("@Column(name = \"" + keyItemTable + "\"" + (!response.isEmpty() ? ", "+response : "") +")");
                    }
                    fileWriter.newLine();
                    if (keyItemTableType != null) fileWriter.write("private " + (keyItemTableType.equals("Text") ? "String" : keyItemTableType) + " " + keyItemTable + ";");
                    fileWriter.newLine();
                }
                fileWriter.write("// Getters e Setters");
                fileWriter.newLine();
                Iterator<String> itTableGettersSetters = jsonNode.get(keyTable).fieldNames();
//              Percorrendo os items da keyTable, para criar o Getters e Setters
                while (itTableGettersSetters.hasNext()) {
//                  Recebendo o nome das keys das keys(key: {key: {}}) do json, agora estamos acessando o nome das colunas
                    String keyItemTable = itTableGettersSetters.next();

//                  Recebendo o type e o length das colunas
                    String keyItemTableType = jsonNode.get(keyTable).get(keyItemTable).has("type") ? jsonNode.get(keyTable).get(keyItemTable).get("type").asText() : null;

                    if (keyItemTableType != null) fileWriter.write("public " + (keyItemTableType.equals("Text") ? "String" : keyItemTableType) + " get" + getUpperCaseIndex(keyItemTable, 0) + "() { return " + keyItemTable + "; }");
                    fileWriter.newLine();
                    if (keyItemTableType != null) fileWriter.write("public void set" + getUpperCaseIndex(keyItemTable, 0) + "(" + (keyItemTableType.equals("Text") ? "String" : keyItemTableType) + " " + keyItemTable + ") { this." + keyItemTable + " = " + keyItemTable + "; }");
                    fileWriter.newLine();
                }

                fileWriter.write("}");
                fileWriter.close();

//              createFileSqlVersion(jsonNode);
            } catch (IOException e) {
                System.out.println("Error ao criar arquivo");
            }
        }
    }

    private static void createFileSqlVersion(JsonNode jsonNode) {
        Iterator<String> itJson = jsonNode.fieldNames();
        while (itJson.hasNext()) {
            String key = itJson.next();
            File dir = new File("src/main/resources/db/migration/");
            File[] files = dir.listFiles((d, nome) -> nome.contains(key));
            File file = new File(dir, "version_1_table_" + key + ".sql");

            if (files != null && files.length > 0) {
                Arrays.sort(files, Comparator.comparing(File::getName));
                File lastFile = files[files.length - 1];

                Matcher matcher = Pattern.compile("version_(\\d+)_table_").matcher(lastFile.getName());
                int versionFile = matcher.find() ? Integer.parseInt(matcher.group(1)) : 1;

                file = new File(dir, "version_" + (versionFile + 1) + "_table_" + key + ".sql");
            }

            try {
                BufferedWriter fileWriter = new BufferedWriter(new FileWriter(file));
                fileWriter.write("CREATE TABLE " + key + " (");
                fileWriter.newLine();
                fileWriter.write("id BIGINT PRIMARY KEY AUTO_INCREMENT,");
                fileWriter.newLine();

                List<String> keyList = new ArrayList<>();
                Iterator<String> itKeyTableList = jsonNode.get(key).fieldNames();
                while (itKeyTableList.hasNext()) {
                    keyList.add(itKeyTableList.next());
                }

                for (int i = 0; i < keyList.size(); i++) {
                    String keyItem = keyList.get(i);
                    String keyType = jsonNode.get(key).get(keyItem).has("type") ? jsonNode.get(key).get(keyItem).get("type").asText() : null;
                    String keyLength = jsonNode.get(key).get(keyItem).has("length") ? jsonNode.get(key).get(keyItem).get("length").asText() : null;

                    if (keyType != null) {
                        assert keyLength != null;
                        String response = getOptionsSQL(keyType, keyLength);
                        fileWriter.write(keyItem + " " + response);
                        if (i < keyList.size() - 1) fileWriter.write(",");
                        fileWriter.newLine();
                    }
                }
                fileWriter.write(");");
                fileWriter.close();
                System.out.println("File criado com exito: " + file.getName());
            } catch (IOException e) {
                System.out.println("Ocorreu um error no file");
            }
        }
    }

    private static String getOptions(String string, String length) {
        return switch (string) {
            case "String" -> "length = " + length;
            case "Text" -> "columnDefinition = \"TEXT\"";
            case "Timestamp" -> "columnDefinition = \"TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP\"";
            default -> "";
        };
    }

    private static String getUpperCaseIndex(String text, int index) {
        if (index >= 0 && !text.isEmpty()) {
            return text.substring(0, index) + Character.toUpperCase(text.charAt(index)) + text.substring(index + 1);
        }
        return "";
    }

    private static String getOptionsSQL(String string, String length) {
        String response = "";
        if (!length.equals("none") && string.equals("String")) {
            response = "varchar(" + (length.isEmpty() ? "255" : length) + ")";
        } else if (string.equals("Integer")) {
            response = "INT";
        } else if (string.equals("Timestamp")) {
            response = "TIMESTAMP";
        } else if (string.equals("Text") || length.equals("none")) {
            response = "TEXT";
        }
        return response;
    }

    private static Object[] httpResponse() {
        Object[] result = new Object[3];
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create("http://168.231.90.250/config_table.json")).build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            result[0] = response.statusCode();
            result[1] = response.body();

            List<String> lastModifiedHeader = response.headers().allValues("Last-Modified");
            result[2] = lastModifiedHeader != null && !lastModifiedHeader.isEmpty() ? lastModifiedHeader.getFirst() : null;
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
        return result;
    }

    public static void validateData(String modification, String body) {
        String timeTxt = "src/main/resources/log_time/time.txt";
        Path path = Paths.get(timeTxt);
        try {
            String lastModification = Files.readString(path);

            ZonedDateTime lastModifiedDate = ZonedDateTime.parse(modification, DateTimeFormatter.RFC_1123_DATE_TIME);
            ZonedDateTime logLastModified = ZonedDateTime.parse(lastModification, DateTimeFormatter.RFC_1123_DATE_TIME);
            int resultado = lastModifiedDate.compareTo(logLastModified);

            if (resultado > 0) {
//              Se maior é por que o arquivo json foi modificado, entao deve haver modificações
                try {
                    String file = Files.readString(Paths.get("src/main/resources/values/db_table.json"));
                    JsonObject jsonLocal = JsonParser.parseString(file).getAsJsonObject();
                    JsonObject jsonExtern = JsonParser.parseString(body).getAsJsonObject();

                    JsonArray jsonArrayLocal = new JsonArray();
                    System.out.println("----- LOCAL -----");
                    for (String key : jsonLocal.keySet()) {
                        JsonObject object = new JsonObject();

                        if (!jsonExtern.has(key)) {
                            object.addProperty("modificationTable", key);
                            jsonArrayLocal.add(object);
                            continue;
                        }

                        JsonObject objectPLocal = jsonLocal.getAsJsonObject(key);
                        JsonObject objectPExtern = jsonExtern.getAsJsonObject(key);

                        for (String subKey : objectPLocal.keySet()) {
                            if (!objectPExtern.has(subKey)) {
                                object.addProperty("table", key);
                                object.addProperty("modificationColumn", subKey);
                                jsonArrayLocal.add(object);
                                continue;
                            }

                            JsonObject subLocal = objectPLocal.getAsJsonObject(subKey);
                            JsonObject subExtern = objectPExtern.getAsJsonObject(subKey);

                            for (Map.Entry<String, JsonElement> entry : subLocal.entrySet()) {
                                String field = entry.getKey();
                                String valueLocal = entry.getValue().getAsString();

//                                if (!subExtern.has(field)) {
//                                    System.out.println("FAILED - pai: " + key + ", filho: " + subKey + ", opt: " + field);
//                                    object.addProperty("pai", key);
//                                    object.addProperty("filho", subKey);
//                                    object.addProperty("filho", subKey);
//                                    continue;
//                                }

                                String valueExtern = subExtern.get(field).getAsString();

                                if (!valueLocal.equals(valueExtern)) {
//                                    System.out.println("FAILED - pai: " + key + ", filho: " + subKey + ", local: " + valueLocal + ", extern: " + valueExtern);
                                    object.addProperty("table", key);
                                    object.addProperty("column", subKey);
                                    object.addProperty("opt", field);
                                    object.addProperty("modificationValue", valueLocal);
                                    jsonArrayLocal.add(object);
                                    object = new JsonObject();
                                }
                            }
                        }
                    }

                    for (JsonElement element : jsonArrayLocal) {
                        System.out.println(element);
                    }

                    System.out.println();

                    JsonArray jsonArrayExtern = new JsonArray();
                    for (String key : jsonExtern.keySet()) {
                        JsonObject object = new JsonObject();

                        if (!jsonLocal.has(key)) {
                            object.addProperty("modificationTable", key);
                            jsonArrayExtern.add(object);
                            continue;
                        }

                        JsonObject objectPExtern = jsonExtern.getAsJsonObject(key);
                        JsonObject objectPLocal = jsonLocal.getAsJsonObject(key);

                        for (String subKey : objectPExtern.keySet()) {
                            if (!objectPLocal.has(subKey)) {
                                object.addProperty("table", key);
                                object.addProperty("modificationColumn", subKey);
                                jsonArrayExtern.add(object);
                                continue;
                            }

                            JsonObject subExtern = objectPExtern.getAsJsonObject(subKey);
                            JsonObject subLocal = objectPLocal.getAsJsonObject(subKey);

                            for (Map.Entry<String, JsonElement> entry : subExtern.entrySet()) {
                                String field = entry.getKey();
                                String valueExtern = entry.getValue().getAsString();

//                                if (!subLocal.has(field)) {
//                                    object.addProperty("table", key);
//                                    object.addProperty("column", subKey);
//                                    object.addProperty("opt", field);
//                                    object.addProperty("modificationValue", valueExtern);
//                                    jsonArrayExtern.add(object);
//                                    object = new JsonObject();
//                                    continue;
//                                }

                                String valueLocal = subLocal.get(field).getAsString();

                                if (!valueExtern.equals(valueLocal)) {
                                    object.addProperty("table", key);
                                    object.addProperty("column", subKey);
                                    object.addProperty("opt", field);
                                    object.addProperty("modificationValue", valueExtern);
                                    jsonArrayExtern.add(object);
                                    object = new JsonObject();
                                }
                            }
                        }
                    }

                    System.out.println("----- EXTERN -----");
                    for (JsonElement element : jsonArrayExtern) {
                        System.out.println(element);
                    }

                    System.out.println();
                    System.out.println("----- RESPONSE ----");
                    for (JsonElement element : jsonArrayExtern) {
                        JsonObject object = element.getAsJsonObject();
                        if (object.has("modificationTable")) {

                            int p = object.get("modificationTable").getAsString().indexOf("__");
                            String idTable = object.get("modificationTable").getAsString().substring(p);

                            for (JsonElement elementLocal : jsonArrayLocal) {
                                JsonObject objectLocal = elementLocal.getAsJsonObject();

                                if (objectLocal.has("modificationTable")) {
                                    int pLocal = objectLocal.get("modificationTable").getAsString().indexOf("__");
                                    String idTableLocal = objectLocal.get("modificationTable").getAsString().substring(pLocal);

                                    if (idTableLocal.equals(idTable)) {
                                        System.out.println(objectLocal.get("modificationTable").getAsString());
                                    }
                                }
                            }
                        }
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }

//                        response[0] = file;
//                        response[1] = json;
//                        List<String> v1Lines = List.of(file.split("\n"));
//                        List<String> v2Lines = List.of(body.split("\n"));
//
//                        Patch<String> patch = DiffUtils.diff(v1Lines, v2Lines);
//                        List<Object> objectList = printDifferences(patch);
//
//                        response[0] = !objectList.isEmpty();
//                        response[1] = objectList;

//                    boolean res = (boolean) response[0];
//                    List<Object> list = (List<Object>) response[1];
//
//                    if (res) {
//                        List<JsonObject> stringList = new ArrayList<>();
//                        Set<String> setKeyPaiDelete = new HashSet<>();
//                        Set<String> setKeyFilhoDelete = new HashSet<>();
//                        for (int i = 0; i < list.size(); i += 3) {
//                            if (i + 2 < list.size()) {
//                                JsonObject jsonObjectBody = JsonParser.parseString(body).getAsJsonObject();
//
//                                String typeModification = (String) list.get(i);
//                                int lineModification = (Integer) list.get(i + 1);
//                                String valueModification = (String) list.get(i + 2);
//
//                                boolean delete = false;
//                                boolean add = false;
//                                JsonObject altObject = new JsonObject();
//                                JsonObject identifyDelete = identifyKeyDeleteJson(lineModification, valueModification);
//
//                                JsonArray altJsonArray = new JsonArray();
//                                for (String pai : jsonObjectBody.keySet()) {
//                                    for (String filho : jsonObjectBody.get(pai).getAsJsonObject().keySet()) {
//                                        JsonObject jsonObject = new JsonObject();
//                                        try {
//                                            String json = Files.readString(Paths.get("src/main/resources/values/db_table.json"));
//                                            JsonObject jsonObj = JsonParser.parseString(json).getAsJsonObject();
//                                            if (jsonObj.has(pai)) {
//                                                if (!jsonObj.get(pai).getAsJsonObject().has(filho)) {
//                                                    JsonObject object = jsonObjectBody.get(pai).getAsJsonObject().get(filho).getAsJsonObject();
//                                                    if (object.has("type") && object.has("length") && object.has("default")) {
//                                                        jsonObject.addProperty("keyDad", pai);
//                                                        jsonObject.addProperty("keySon", filho);
//                                                        jsonObject.addProperty("keyType", object.get("type").getAsString());
//                                                        jsonObject.addProperty("keyLength", object.get("length").getAsString());
//                                                        jsonObject.addProperty("keyDefault", object.get("default").getAsString());
//
//                                                        altJsonArray.add(jsonObject);
//                                                        add = true;
//                                                    }
//                                                }
//                                            }
//                                        } catch (IOException e) {
//                                            throw new RuntimeException(e);
//                                        }
//                                    }
//                                }
//
//                                if (identifyDelete.has("keyDad") && !identifyDelete.has("keySon")) {
//                                    if (!jsonObjectBody.has(identifyDelete.get("keyDad").getAsString())) {
//                                        if (identifyDelete.has("valueColumnModification")) {
//                                            altObject.addProperty("keyDad", identifyDelete.get("keyDad").getAsString());
//                                            altObject.addProperty("valueColumnModification", identifyDelete.get("keyDad").getAsString());
//                                        }
//                                        delete = true;
//                                    }
//                                } else if (identifyDelete.has("keyDad") && identifyDelete.has("keySon")) {
//                                    if (!jsonObjectBody.has(identifyDelete.get("keyDad").getAsString()) ||
//                                            !jsonObjectBody.get(identifyDelete.get("keyDad").getAsString()).getAsJsonObject().has(identifyDelete.get("keySon").getAsString())) {
//                                                if (identifyDelete.has("valueColumnModification")) {
//                                                    altObject.addProperty("keyDad", identifyDelete.get("keyDad").getAsString());
//                                                    altObject.addProperty("keySon", identifyDelete.get("keySon").getAsString());
//                                                    altObject.addProperty("valueColumnModification", identifyDelete.get("keySon").getAsString());
//                                                }
//                                                delete = true;
//                                            }
//                                }
//
//
//                                if ((!typeModification.equals("DELETE") || add) && !delete) {
//                                    if (add) {
//                                        for (JsonElement element : altJsonArray) {
//                                            JsonObject object = element.getAsJsonObject();
//                                            JsonObject jsonObject = createListFormat(object, "INSERT", jsonObjectBody);
//                                            stringList.add(jsonObject);
////                                            System.out.println(jsonObject);
//                                        }
//                                    } else {
//                                        JsonObject object = identifyKeyJson(body, lineModification, valueModification);
//                                        JsonObject jsonObject = createListFormat(object, typeModification, jsonObjectBody);
//                                        stringList.add(jsonObject);
//                                    }
//                                } else {
//                                    JsonObject object = delete ? altObject : identifyKeyDeleteJson(lineModification, valueModification);
//
//                                    JsonObject jsonObject = new JsonObject();
//                                    if (object.has("valueTableModification") && setKeyPaiDelete.add(object.get("valueTableModification").getAsString())) {
//                                        jsonObject.addProperty("typeModification", "DELETE");
//                                        jsonObject.addProperty("keyPai", object.get("valueTableModification").getAsString());
//                                    } else if (object.has("keyDad") && !setKeyPaiDelete.contains(object.get("keyDad").getAsString())) {
//                                        if (object.has("valueColumnModification") && object.has("keyDad") && setKeyFilhoDelete.add(object.get("valueColumnModification").getAsString())) {
//                                            jsonObject.addProperty("typeModification", "DELETE");
//                                            jsonObject.addProperty("keyPai", object.get("keyDad").getAsString());
//                                            jsonObject.addProperty("keyFilho", object.get("valueColumnModification").getAsString());
//                                        }
//                                    }
//                                    if (!jsonObject.isEmpty()) {
//                                        stringList.add(jsonObject);
//                                    }
//                                }
//                            }
//                        }
//
//                        JsonArray jsonArray = new JsonArray();
//                        for (int i = 0; i < stringList.size(); i++) {
//                            JsonObject obj = stringList.get(i).getAsJsonObject();
//                            JsonObject object = new JsonObject();
//
//                            if (obj.has("keyPai")) object.addProperty("keyPai", obj.get("keyPai").getAsString());
//                            if (obj.has("keyFilho")) object.addProperty("keyFilho", obj.get("keyFilho").getAsString());
//                            if (obj.has("typeModification")) object.addProperty("typeModification", obj.get("typeModification").getAsString());
//                            if (obj.has("valueTableModification")) object.addProperty("valueTableModification", obj.get("valueTableModification").getAsString());
//                            if (obj.has("valueColumnModification")) object.addProperty("valueColumnModification", obj.get("valueColumnModification").getAsString());
//                            if (obj.has("valueItemModification")) object.addProperty("valueItemModification", obj.get("valueItemModification").getAsString());
//                            if (obj.has("keyType")) object.addProperty("keyType", obj.get("keyType").getAsString());
//                            if (obj.has("keyLength")) object.addProperty("keyLength", obj.get("keyLength").getAsString());
//                            if (obj.has("keyDefault")) object.addProperty("keyDefault", obj.get("keyDefault").getAsString());
//
//                            if (i >= 1 && i < stringList.size()) {
//                                if (obj.getAsJsonObject().has("valueColumnModification") &&
//                                        obj.getAsJsonObject().has("keyPai") &&
//                                        obj.getAsJsonObject().has("keyFilho")) {
//
//                                    for (JsonObject jsonObject : stringList) {
//                                        JsonObject item = jsonObject.getAsJsonObject();
//                                        if (item.has("keyPai") && item.has("keyFilho") && item.has("valueColumnModification")
//                                                && obj.get("keyFilho").getAsString().equals(item.get("keyFilho").getAsString())
//                                                && !item.get("keyFilho").getAsString().equals(item.get("valueColumnModification").getAsString())) {
//                                            object.addProperty("old_column", item.getAsJsonObject().get("valueColumnModification").getAsString());
//                                        }
//                                    }
//                                } else if (obj.getAsJsonObject().has("keyPai") && obj.getAsJsonObject().has("valueTableModification")) {
//                                    for (JsonObject jsonObject : stringList) {
//                                        JsonObject item = jsonObject.getAsJsonObject();
//
//                                        if (item.has("keyPai") && item.has("valueTableModification")
//                                                && obj.get("keyPai").getAsString().equals(item.get("keyPai").getAsString())
//                                                && !item.get("keyPai").getAsString().equals(item.get("valueTableModification").getAsString())) {
//                                            object.addProperty("old_table", item.getAsJsonObject().get("valueTableModification").getAsString());
//                                        }
//                                    }
//                                }
//                            }
////                            System.out.println(object);
//                            jsonArray.add(object);
//                        }
//
////                        System.out.println(jsonArray);
//
//                        formatSQL(jsonArray, body, modification);
//                    } else {
//                        System.out.println("Sem mudancas no momento!");
//                    }
//                }).join();
            } else {
                System.out.println("Nada para ser comparado");
            }
        } catch (IOException _) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(timeTxt))) {
                writer.write(modification);

                BufferedWriter fileJson = new BufferedWriter(new FileWriter("src/main/resources/values/db_table.json"));
                fileJson.write(body);
                fileJson.close();

                createFileSqlDDL(new ObjectMapper().readTree(body));
            } catch (IOException e) {
                System.out.println("Error ao criar file!");
            }
        }
    }

    private static JsonObject createListFormat(JsonObject object, String typeModification, JsonObject jsonObjectBody) {
        String keyDad = object.has("keyDad") ? object.get("keyDad").getAsString() : null;
        String keySon = object.has("keySon") ? object.get("keySon").getAsString() : null;
        String valueTableModification = object.has("valueTableModification") ? object.get("valueTableModification").getAsString() : null;
        String valueColumnModification = object.has("valueColumnModification") ? object.get("valueColumnModification").getAsString() : null;
        String valueItemModification = object.has("valueItemModification") ? object.get("valueItemModification").getAsString() : null;

        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("typeModification", typeModification);
        if (keyDad != null) {
            JsonObject json = jsonObjectBody.getAsJsonObject(keyDad);
            jsonObject.addProperty("keyPai", keyDad);
            if (keySon != null) {
                jsonObject.addProperty("keyFilho", keySon);

                if (json.has(keySon)) {
                    JsonObject item = json.get(keySon).getAsJsonObject();
                    if (item.has("type")) {
                        jsonObject.addProperty("keyType", item.get("type").getAsString());
                    }
                    if (item.has("length")) {
                        jsonObject.addProperty("keyLength", item.get("length").getAsString());
                    }
                    if (item.has("default")) {
                        jsonObject.addProperty("keyDefault", item.get("default").getAsString());
                    }
                }
            }
            if (valueTableModification != null) {
                jsonObject.addProperty("valueTableModification", valueTableModification);
            }
            if (valueColumnModification != null) {
                jsonObject.addProperty("valueColumnModification", valueColumnModification);
            }
            if (valueItemModification != null) {
                jsonObject.addProperty("valueItemModification", valueItemModification);
            }
        }
        return jsonObject;
    }

    private static JsonArray groupJsonObjects(List<JsonObject> objects) {
        JsonArray jsonArray = new JsonArray();
        JsonObject jsonObject = null;
        for (JsonObject object : objects) {
            if (jsonObject == null) jsonObject = new JsonObject();
            if (object.has("modify") && object.has("pai") && object.has("modifyType")) {
                jsonObject.addProperty("pai", object.get("pai").getAsString());
                jsonObject.addProperty("modify", object.get("modify").getAsString());
                jsonObject.addProperty("modifyType", object.get("modifyType").getAsString());
            }
            if (object.has("column")) {
                jsonObject.addProperty("column", object.get("column").getAsString());
            }
            if (object.has("type")) {
                jsonObject.addProperty("type", object.get("type").getAsString());
            }
            if (object.has("table")) {
                jsonObject.addProperty("table", object.get("table").getAsString());
            }
            if (object.has("length")) {
                jsonObject.addProperty("length", object.get("length").getAsString());
            }
            if (object.has("default")) {
                jsonObject.addProperty("default", object.get("default").getAsString());
            }
            if (object.has(".")) {
                jsonArray.add(jsonObject);
                jsonObject = null;
            }
        }
        return jsonArray;
    }

    private static List<Object> printDifferences(Patch<String> patch) {
        List<Object> list = new ArrayList<>();
        for (Delta<String> delta : patch.getDeltas()) {
            int startLineV1 = delta.getOriginal().getPosition() + 1;
            int startLineV2 = delta.getRevised().getPosition() + 1;

            if (delta.getType() == Delta.TYPE.INSERT) {
                for (String line : delta.getRevised().getLines()) {
                    list.add("INSERT");
                    list.add(startLineV2);
                    list.add(line);
                    startLineV2++;
                }
            } else if (delta.getType() == Delta.TYPE.DELETE) {
                for (String line : delta.getOriginal().getLines()) {
                    list.add("DELETE");
                    list.add(startLineV1);
                    list.add(line);
                    startLineV1++;
                }
            } else if (delta.getType() == Delta.TYPE.CHANGE) {
                for (String line : delta.getOriginal().getLines()) {
                    list.add("CHANGE1");
                    list.add(startLineV1);
                    list.add(line);
                    startLineV1++;
                }
                for (String line : delta.getRevised().getLines()) {
                    list.add("CHANGE2");
                    list.add(startLineV2);
                    list.add(line);
                    startLineV2++;
                }
            }
        }
        return list;
    }

    private static void createFileSqlDDL(JsonNode jsonNode) {
        Iterator<String> itJson = jsonNode.fieldNames();
        File dir = new File("src/main/resources/ddl/");
        File file = new File(dir, "config.sql");
        try {
            BufferedWriter fileWriter = new BufferedWriter(new FileWriter(file));
            while (itJson.hasNext()) {
                String key = itJson.next();
                    fileWriter.write("CREATE TABLE IF NOT EXISTS " + key + " (");
                    fileWriter.newLine();
                    fileWriter.write("id BIGINT PRIMARY KEY AUTO_INCREMENT,");
                    fileWriter.newLine();

                    List<String> keyList = new ArrayList<>();
                    Iterator<String> itKeyTableList = jsonNode.get(key).fieldNames();
                    while (itKeyTableList.hasNext()) {
                        keyList.add(itKeyTableList.next());
                    }

                    for (int i = 0; i < keyList.size(); i++) {
                        String keyItem = keyList.get(i);
                        if (jsonNode.get(key).get(keyItem).has("type") && jsonNode.get(key).get(keyItem).has("length") &&
                                jsonNode.get(key).get(keyItem).has("default")) {

                            String keyType = jsonNode.get(key).get(keyItem).get("type").asText();
                            String keyLength = jsonNode.get(key).get(keyItem).get("length").asText();
                            String keyDefault = jsonNode.get(key).get(keyItem).get("default").asText();

                            String response = getOptionsSQL(keyType, keyLength) + (keyDefault.equals("Nenhum") ? " NOT NULL" : " NOT NULL DEFAULT " + keyDefault);

                            fileWriter.write(keyItem + " " + response);
                            if (i < keyList.size() - 1) fileWriter.write(",");
                            fileWriter.newLine();
                        }
                    }
                    fileWriter.write(");\n");
                    System.out.println("File criado com exito: " + file.getName());

            }
            fileWriter.close();
            new ConfigSQL().execSql(file);
        } catch (IOException e) {
            System.out.println("Ocorreu um error no file");
        }
    }

    private static JsonObject identifyKeyJson(String json, int lineModification, String m) {
        List<String> linesString = List.of(json.split("\n"));
        lineModification = lineModification - 1;
        int count = 0;
        JsonObject jsonObject = null;
        for (int i = lineModification; i >= 0; i--) {
            if (linesString.size() > i) {
                if (jsonObject == null) jsonObject = new JsonObject();

                String line = linesString.get(i);

                if (lineModification == i) {
                    if (line.contains(":") && line.contains("{") && !line.contains("table")) {
                        jsonObject.addProperty("valueColumnModification", clearStringKey(m));
                    } else if (line.contains("table")) {
                        jsonObject.addProperty("valueTableModification", clearStringKey(m));
                    } else {
                        jsonObject.addProperty("valueItemModification", clearStringKey(m));
                    }
                }

                if (line.contains(":") && line.contains("{") && line.contains("table") && count != 1) {
                    jsonObject.addProperty("keyDad", clearStringKey(line));
                    count = 1;
                } else if (line.contains(":") && line.contains("{") && count != 2) {
                    jsonObject.addProperty("keySon", clearStringKey(line));
                    count = 2;
                }


                if (!jsonObject.isEmpty()) {
                    if (jsonObject.has("keyDad") &&
                            (jsonObject.has("valueTableModification") ||
                                    jsonObject.has("valueColumnModification") ||
                                    jsonObject.has("valueItemModification"))) {
                        break;
                    }
                }
            }
        }
        return jsonObject;
    }

    private static JsonObject identifyKeyDeleteJson(int l, String v) {
        JsonObject jsonObject = null;
        l = l - 1;
        try {
            String json = Files.readString(Paths.get("src/main/resources/values/db_table.json"));
            List<String> linesString = List.of(json.split("\n"));
            int count = 0;
            for (int i = l; i >= 0; i--) {
                if (linesString.size() > i) {
                    if (jsonObject == null) jsonObject = new JsonObject();

                    String line = linesString.get(i);

                    if (l == i) {
                        if (line.contains(":") && line.contains("{") && !line.contains("table")) {
                            jsonObject.addProperty("valueColumnModification", clearStringKey(v));
                        } else if (line.contains("table")) {
                            jsonObject.addProperty("valueTableModification", clearStringKey(line));
                        } else {
                            jsonObject.addProperty("valueItemModification", clearStringKey(v));
                        }
                    }

                    if (line.contains(":") && line.contains("{") && line.contains("table") && count != 1) {
                        jsonObject.addProperty("keyDad", clearStringKey(line));
                        count = 1;
                    } else if (line.contains(":") && line.contains("{") && count != 2) {
                        jsonObject.addProperty("keySon", clearStringKey(line));
                        count = 2;
                    }

                    if (!jsonObject.isEmpty()) {
                        if (jsonObject.has("keyDad") &&
                                (jsonObject.has("valueTableModification") ||
                                        jsonObject.has("valueColumnModification") ||
                                        jsonObject.has("valueItemModification"))) {
                            break;
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return jsonObject;
    }

    private static String clearStringKey(String s) {
        return s.replaceAll(" ", "").replaceAll("\"","").replace(":","").
                replace(",","").replace("{","").replace("}","");
    }

    private static String identifyColumnJson(String body, int line) {
        List<String> linesString = List.of(body.split("\n"));
        String response = "";
        for (int i = line; i >= 0; i--) {
            if (linesString.size() > i) {
                if (linesString.get(i).chars().filter(c -> c == ' ').count() == 5) {
                    response = linesString.get(i).replaceAll(" ", "").replace(":", "").replace("{", "");
                    break;
                }
            }
        }
        return response;
    }

    private static JsonObject formatValue(String value, String pai, String type, String modifyType, String length, String defaultS, String typeS) {
        JsonObject jsonObject = new JsonObject();
        if (!clearString(value).isEmpty()) jsonObject.addProperty("modify", type);
        if (!clearString(value).isEmpty()) jsonObject.addProperty("pai", clearString(pai));
        if (!clearString(value).isEmpty()) jsonObject.addProperty("modifyType", clearString(modifyType));
        if (value.contains("type")) {
            jsonObject.addProperty("type", clearString(value));
        } else if (value.contains("length")) {
            jsonObject.addProperty("length", clearString(value));
        } else if (value.contains("default")) {
            jsonObject.addProperty("default", clearString(value));
        } else {
            if (!clearString(value).isEmpty()) {
                jsonObject.addProperty(clearString(value).equals(clearString(pai)) ? "table" : "column", clearString(value));
            }
        }
        if (!value.contains("type") && !typeS.isEmpty()) {
            jsonObject.addProperty("type", clearString(typeS));
        }
        if (!value.contains("length") && !typeS.isEmpty()) {
            jsonObject.addProperty("length", clearString(length));
        }
        if (!value.contains("default") && !typeS.isEmpty()) {
            jsonObject.addProperty("default", clearString(defaultS));
        }
        return jsonObject;
    }

    private static String clearString(String s) {
        return s.replaceAll(" ", "").replaceAll("\"","").
                replaceAll("[\"{}]","").replace(":","").
                replace("type","").replace("length","").
                replace("default","").replace(",","");
    }

    private static void formatSQL(JsonArray list, String b, String m) {
        Map<String, String> alterCommands = new LinkedHashMap<>();
//        JsonArray order = orderByModify(list);
        List<String> tableCreated = new ArrayList<>();

        for (JsonElement element : list) {
            JsonObject object = element.getAsJsonObject();

//            System.out.println(object);

            if (object.has("typeModification")) {
                String modify = object.get("typeModification").getAsString();

                switch (modify) {
                    case "INSERT" -> {
                        if (object.has("keyPai")) {
                            String table = object.get("keyPai").getAsString();

                            if (object.has("valueTableModification")) {
//                              Create table
                                String valueTableModification = object.get("valueTableModification").getAsString();
                                String key = table + ".create.insert." + valueTableModification;
                                String sql = "CREATE TABLE `" + table + "` ( id BIGINT PRIMARY KEY AUTO_INCREMENT );";
                                alterCommands.put(key, sql);

                                tableCreated.add(valueTableModification);
                            } else if (object.has("keyFilho") && object.has("keyType")
                                    && object.has("keyLength") && object.has("keyDefault")) {
//                              Insert
                                String column = object.get("keyFilho").getAsString();
                                String optType = object.get("keyType").getAsString();
                                String optLength = object.get("keyLength").getAsString();
                                String optDefault = object.get("keyDefault").getAsString();
                                String defaultResult = optDefault.equals("Nenhum") ? " NOT NULL" : " DEFAULT " + optDefault;

                                String key = table + ".insert." + column;
                                String sql = "ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + getOptionsSQL(optType, optLength) + defaultResult + ";";
                                alterCommands.put(key, sql);
                            }
                        }
                    }
                    case "CHANGE2" -> {
                        if (object.has("keyPai")) {
                            String table = object.get("keyPai").getAsString();

                            if (object.has("valueTableModification")) {
//                              Create table
                                String valueTableModification = object.get("valueTableModification").getAsString();
                                String key = table + ".create.change." + valueTableModification;
                                String sql = "CREATE TABLE `" + table + "` ( id BIGINT PRIMARY KEY AUTO_INCREMENT );";
                                alterCommands.put(key, sql);
                                tableCreated.add(valueTableModification);
                            } else if (object.has("keyPai") && object.has("old_table")) {
//                              Rename table
                                String keyPai = object.get("keyPai").getAsString();
                                String old_table = object.get("old_table").getAsString();
                                String key = table + ".rename.table." + keyPai;

                                String sql = "RENAME TABLE `" + old_table + " TO " + keyPai + ";";
                                alterCommands.put(key, sql);
                            } else if (object.has("keyFilho") && object.has("old_column")) {
//                              Rename column
                                String column = object.get("keyFilho").getAsString();
                                String old_column = object.get("old_column").getAsString();

                                String key = table + ".insert.column." + column;
                                String sql = "ALTER TABLE `" + table + "` RENAME COLUMN " + old_column + " TO " + column + ";";
                                alterCommands.put(key, sql);
                            } else if (object.has("keyFilho") && object.has("keyType")
                                    && object.has("keyLength") && object.has("keyDefault")) {
//                              Modify column
                                String column = object.get("keyFilho").getAsString();
                                String optType = object.get("keyType").getAsString();
                                String optLength = object.get("keyLength").getAsString();
                                String optDefault = object.get("keyDefault").getAsString();
                                String defaultResult = optDefault.equals("Nenhum") ? " NOT NULL" : " NOT NULL DEFAULT " + optDefault;

                                String key = table + ".modify." + column;
                                String sql;
                                if (!tableCreated.isEmpty() && tableCreated.contains(table)) {
                                    sql = "ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + getOptionsSQL(optType, optLength) + defaultResult + ";";
                                } else {
                                    sql = "ALTER TABLE `" + table + "` MODIFY COLUMN " + column + " " + getOptionsSQL(optType, optLength) + defaultResult + ";";
                                }

                                alterCommands.put(key, sql);
                            }
                        }
                    }
                    case "DELETE" -> {
                        if (object.has("keyPai") && !object.has("keyFilho")) {
//                          Delete table
                            String keyPai = object.get("keyPai").getAsString();

                            String key = keyPai + ".delete.table";
                            String sql = "DROP TABLE `" + keyPai + "`;";
                            alterCommands.put(key, sql);
                        } else if (object.has("keyPai") && object.has("keyFilho")) {
//                          Delete column
                            String keyPai = object.get("keyPai").getAsString();
                            String keyFilho = object.get("keyFilho").getAsString();

                            String key = keyPai + ".delete.table." + keyFilho;
                            String sql = "ALTER TABLE `" + keyPai + "` DROP `" + keyFilho + "`;";
                            alterCommands.put(key, sql);
                        }
                    }
                }
            }
        }

        StringBuilder query = new StringBuilder();
        for (String entry : alterCommands.values()) {
            if (entry.contains("CREATE TABLE")) {
                query.append(entry).append("\n");
            }
        }
        for (String entry : alterCommands.values()) {
            if (entry.contains("RENAME TABLE")) {
                query.append(entry).append("\n");
            }
        }
        for (String entry : alterCommands.values()) {
            if (entry.contains("RENAME COLUMN")) {
                query.append(entry).append("\n");
            }
        }
        for (String entry : alterCommands.values()) {
            if (entry.contains("ADD COLUMN")) {
                query.append(entry).append("\n");
            }
        }
        for (String entry : alterCommands.values()) {
            if (entry.contains("MODIFY COLUMN")) {
                query.append(entry).append("\n");
            }
        }
        for (String entry : alterCommands.values()) {
            if (entry.contains("DROP")) {
                query.append(entry).append("\n");
            }
        }

        System.out.println(query);

//        File dir = new File("src/main/resources/ddl/");
//        File file = new File(dir, "config.sql");
//
//        try {
//            BufferedWriter createConfigSQL = new BufferedWriter(new FileWriter(file));
//            createConfigSQL.write(String.valueOf(query));
//            createConfigSQL.close();
//
//            CompletableFuture.supplyAsync(() -> new ConfigSQL().execSql(file)).thenAccept(response -> {
//                if (response.get("success").getAsBoolean()) {
//                    File dirJson = new File("src/main/resources/values/");
//                    File fileJson = new File(dirJson, "db_table.json");
//                    File dirTxt = new File("src/main/resources/log_time/");
//                    File fileTxt = new File(dirTxt, "time.txt");
//                    try {
//                        BufferedWriter json = new BufferedWriter(new FileWriter(fileJson));
//                        json.write(b);
//                        json.close();
//
//                        BufferedWriter txt = new BufferedWriter(new FileWriter(fileTxt));
//                        txt.write(m);
//                        txt.close();
//                    } catch (IOException e) {
//                        System.out.println("Ocorreu um erro ao criar o file json");
//                    }
//                } else {
//                    if (response.has("error")) System.out.println(response.get("error").getAsString());
//                    if (response.has("exception")) System.out.println(response.get("exception").getAsString());
//                }
//            }).join();
//        } catch (IOException e) {
//            System.out.println("Ocorreu um error ao criar o config.sql");
//        }
    }

    private static List<String> identifyKey(String string) {
        List<String> deleteSplit = List.of(string.split("\n"));
        List<String> stringList = new ArrayList<>();
        for (String i : deleteSplit) {
            if (i.contains(": {")) {
                stringList.add(i.replaceAll(" ","").replaceAll("\"","").replace(":{",""));
            }
        }
        return stringList;
    }

    private static JsonArray orderByModify(JsonArray jsonArray) {
        JsonArray array = new JsonArray();
        for (JsonElement element : jsonArray) {
            JsonObject obj = element.getAsJsonObject();
            if (obj.has("modify") && obj.get("modify").getAsString().equals("CHANGE2") && obj.has("old_column")) {
                array.add(obj);
            }
        }
        for (JsonElement element : jsonArray) {
            JsonObject obj = element.getAsJsonObject();
            if (obj.has("modify") && !obj.get("modify").getAsString().equals("CHANGE2")) {
                array.add(obj);
            }
        }
        for (JsonElement element : jsonArray) {
            JsonObject obj = element.getAsJsonObject();
            if (obj.has("modify") && obj.get("modify").getAsString().equals("CHANGE2")) {
                if (!obj.has("old_column")) {
                    array.add(obj);
                }
            }
        }
        return array;
    }
}
