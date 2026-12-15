package com.simplekv;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class Storage {

    private static final String DEFAULT_FILE_NAME = "data.db";
    private static String fileName = DEFAULT_FILE_NAME;

    public static void setFileName(String newFileName) {
        fileName = newFileName;
    }

    public static void resetFileName() {
        fileName = DEFAULT_FILE_NAME;
    }

    public static boolean save(String operation) {
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(fileName, true))) {

            writer.write(operation);
            writer.newLine();
            writer.flush();
            return true;

        } catch (IOException e) {
            System.out.println("Storage error: " + e.getMessage());
            return false;
        }
    }

    public static void load(Database database) {
        String[] pendingOperations = new String[10];
        int pendingSize = 0;
        boolean transactionInProgress = false;

        try (BufferedReader reader = new BufferedReader(
                new FileReader(fileName))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.equals("TXBEGIN")) {
                    transactionInProgress = true;
                    pendingSize = 0;
                    continue;
                }

                if (line.equals("TXCOMMIT")) {
                    if (transactionInProgress) {
                        for (int i = 0; i < pendingSize; i++) {
                            applyRecord(database, pendingOperations[i]);
                        }
                    }

                    transactionInProgress = false;
                    pendingSize = 0;
                    continue;
                }

                if (transactionInProgress) {
                    if (pendingSize == pendingOperations.length) {
                        String[] expanded =
                                new String[pendingOperations.length * 2];

                        for (int i = 0; i < pendingSize; i++) {
                            expanded[i] = pendingOperations[i];
                        }

                        pendingOperations = expanded;
                    }

                    pendingOperations[pendingSize++] = line;
                } else {
                    applyRecord(database, line);
                }
            }

        } catch (IOException e) {
            // A missing database file is normal on the first run.
        }
    }

    private static void applyRecord(Database database, String line) {
        String[] parts = line.split("\t", 4);

        if (parts.length == 0) {
            return;
        }

        switch (parts[0]) {
            case "SET":
                if (parts.length == 3) {
                    database.setFromStorage(parts[1], parts[2]);
                }
                break;

            case "DEL":
                if (parts.length == 2) {
                    database.deleteFromStorage(parts[1]);
                }
                break;

            case "FLUSHDB":
                database.clearFromStorage();
                break;

            case "EXPIRE":
                if (parts.length == 3) {
                    try {
                        long expirationTime = Long.parseLong(parts[2]);
                        database.expireFromStorage(
                                parts[1], expirationTime);
                    } catch (NumberFormatException e) {
                        // Ignore invalid expiration records.
                    }
                }
                break;

            case "HSET":
                if (parts.length == 4) {
                    database.hsetFromStorage(
                            parts[1], parts[2], parts[3]);
                }
                break;

            case "LPUSH":
                if (parts.length == 3) {
                    database.lpushFromStorage(parts[1], parts[2]);
                }
                break;

            case "RPUSH":
                if (parts.length == 3) {
                    database.rpushFromStorage(parts[1], parts[2]);
                }
                break;

            default:
                // Ignore unrecognized records.
                break;
        }
    }
}
