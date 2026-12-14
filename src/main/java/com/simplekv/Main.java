package com.simplekv;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Database database = new Database();

        // Load previously saved data.
        Storage.load(database);

        Scanner scanner = new Scanner(System.in);

        System.out.println("Simple Key-Value Store");
        System.out.println("Type EXIT to quit.");

        while (true) {

            System.out.print("> ");

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            // Preserve values containing spaces for commands
            // that accept a final value argument.
            String[] parts = input.split("\\s+", 4);

            String command = parts[0].toUpperCase();

            try {

                switch (command) {

                    // =========================
                    // BASIC KEY-VALUE COMMANDS
                    // =========================

                    case "SET": {
                        String[] setParts = input.split("\\s+", 3);

                        if (setParts.length < 3) {
                            System.out.println(
                                    "Usage: SET key value"
                            );
                            break;
                        }

                        database.set(setParts[1], setParts[2]);
                        System.out.println("OK");
                        break;
                    }

                    case "GET": {
                        if (parts.length < 2) {
                            System.out.println("Usage: GET key");
                            break;
                        }

                        String value = database.get(parts[1]);

                        System.out.println(
                                value == null ? "(nil)" : value
                        );
                        break;
                    }

                    case "DEL": {
                        if (parts.length < 2) {
                            System.out.println("Usage: DEL key");
                            break;
                        }

                        System.out.println(
                                database.delete(parts[1]) ? 1 : 0
                        );
                        break;
                    }

                    case "EXISTS": {
                        if (parts.length < 2) {
                            System.out.println("Usage: EXISTS key");
                            break;
                        }

                        System.out.println(
                                database.exists(parts[1]) ? 1 : 0
                        );
                        break;
                    }

                    case "MSET": {
                        String[] values = input.split("\\s+");

                        if (values.length < 3
                                || values.length % 2 == 0) {
                            System.out.println(
                                    "Usage: MSET key value [key value ...]"
                            );
                            break;
                        }

                        for (int i = 1; i < values.length; i += 2) {
                            database.set(
                                    values[i],
                                    values[i + 1]
                            );
                        }

                        System.out.println("OK");
                        break;
                    }

                    case "MGET": {
                        String[] values = input.split("\\s+");

                        if (values.length < 2) {
                            System.out.println(
                                    "Usage: MGET key [key ...]"
                            );
                            break;
                        }

                        String[] keys =
                                new String[values.length - 1];

                        for (int i = 1; i < values.length; i++) {
                            keys[i - 1] = values[i];
                        }

                        String[] results = database.mget(keys);

                        for (String result : results) {
                            System.out.println(
                                    result == null ? "(nil)" : result
                            );
                        }

                        break;
                    }

                    case "FLUSHDB": {
                        database.flushDB();
                        System.out.println("OK");
                        break;
                    }

                    // =========================
                    // NUMBER COMMANDS
                    // =========================

                    case "INCR": {
                        if (parts.length < 2) {
                            System.out.println("Usage: INCR key");
                            break;
                        }

                        System.out.println(
                                database.incr(parts[1])
                        );
                        break;
                    }

                    case "DECR": {
                        if (parts.length < 2) {
                            System.out.println("Usage: DECR key");
                            break;
                        }

                        System.out.println(
                                database.decr(parts[1])
                        );
                        break;
                    }

                    // =========================
                    // EXPIRATION COMMANDS
                    // =========================

                    case "EXPIRE": {
                        if (parts.length < 3) {
                            System.out.println(
                                    "Usage: EXPIRE key seconds"
                            );
                            break;
                        }

                        long seconds =
                                Long.parseLong(parts[2]);

                        System.out.println(
                                database.expire(parts[1], seconds)
                                        ? 1 : 0
                        );
                        break;
                    }

                    case "TTL": {
                        if (parts.length < 2) {
                            System.out.println("Usage: TTL key");
                            break;
                        }

                        System.out.println(
                                database.ttl(parts[1])
                        );
                        break;
                    }

                    // =========================
                    // RANGE COMMAND
                    // =========================

                    case "RANGE": {
                        if (parts.length < 3) {
                            System.out.println(
                                    "Usage: RANGE start end"
                            );
                            break;
                        }

                        String[] results =
                                database.range(parts[1], parts[2]);

                        for (String result : results) {
                            System.out.println(result);
                        }

                        break;
                    }

                    // =========================
                    // HASH COMMANDS
                    // =========================

                    case "HSET": {
                        String[] hashParts =
                                input.split("\\s+", 4);

                        if (hashParts.length < 4) {
                            System.out.println(
                                    "Usage: HSET hash field value"
                            );
                            break;
                        }

                        database.hset(
                                hashParts[1],
                                hashParts[2],
                                hashParts[3]
                        );

                        System.out.println("OK");
                        break;
                    }

                    case "HGET": {
                        if (parts.length < 3) {
                            System.out.println(
                                    "Usage: HGET hash field"
                            );
                            break;
                        }

                        String value = database.hget(
                                parts[1],
                                parts[2]
                        );

                        System.out.println(
                                value == null ? "(nil)" : value
                        );
                        break;
                    }

                    case "HGETALL": {
                        if (parts.length < 2) {
                            System.out.println(
                                    "Usage: HGETALL hash"
                            );
                            break;
                        }

                        String[] results =
                                database.hgetAll(parts[1]);

                        for (String result : results) {
                            System.out.println(result);
                        }

                        break;
                    }

                    // =========================
                    // LIST COMMANDS
                    // =========================

                    case "LPUSH": {
                        String[] listParts =
                                input.split("\\s+", 3);

                        if (listParts.length < 3) {
                            System.out.println(
                                    "Usage: LPUSH key value"
                            );
                            break;
                        }

                        database.lpush(
                                listParts[1],
                                listParts[2]
                        );

                        System.out.println("OK");
                        break;
                    }

                    case "RPUSH": {
                        String[] listParts =
                                input.split("\\s+", 3);

                        if (listParts.length < 3) {
                            System.out.println(
                                    "Usage: RPUSH key value"
                            );
                            break;
                        }

                        database.rpush(
                                listParts[1],
                                listParts[2]
                        );

                        System.out.println("OK");
                        break;
                    }

                    case "LRANGE": {
                        if (parts.length < 4) {
                            System.out.println(
                                    "Usage: LRANGE key start stop"
                            );
                            break;
                        }

                        int start = Integer.parseInt(parts[2]);
                        int stop = Integer.parseInt(parts[3]);

                        String[] results =
                                database.lrange(
                                        parts[1],
                                        start,
                                        stop
                                );

                        for (String result : results) {
                            System.out.println(result);
                        }

                        break;
                    }

                    // =========================
                    // TRANSACTION COMMANDS
                    // =========================

                    case "BEGIN": {
                        System.out.println(
                                database.begin() ? "OK"
                                        : "ERR transaction already active"
                        );
                        break;
                    }

                    case "COMMIT": {
                        System.out.println(
                                database.commit() ? "OK"
                                        : "ERR no active transaction"
                        );
                        break;
                    }

                    case "ABORT": {
                        System.out.println(
                                database.abort() ? "OK"
                                        : "ERR no active transaction"
                        );
                        break;
                    }

                    // =========================
                    // EXIT COMMAND
                    // =========================

                    case "EXIT": {
                        System.out.println("Goodbye!");
                        scanner.close();
                        return;
                    }

                    default:
                        System.out.println("Unknown command.");
                        break;
                }

            } catch (NumberFormatException e) {
                System.out.println("ERR invalid number");
            }
        }
    }
}

