package com.simplekv;

import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

public class DatabaseTests {

    @TempDir
    Path tempDir;

    @BeforeEach
    public void setUp() {
        Storage.setFileName(
                tempDir.resolve("test-data.db").toString()
        );
    }

    @AfterEach
    public void tearDown() {
        Storage.resetFileName();
    }

    @Test
    public void testSetAndGet() {
        Database database = new Database();

        database.set("name", "Carlos");

        assertEquals("Carlos", database.get("name"));
    }

    @Test
    public void testDelete() {
        Database database = new Database();

        database.set("name", "Carlos");

        assertTrue(database.delete("name"));
        assertNull(database.get("name"));
    }

    @Test
    public void testExists() {
        Database database = new Database();

        database.set("name", "Carlos");

        assertTrue(database.exists("name"));
        assertFalse(database.exists("missing"));
    }

    @Test
    public void testIncrementAndDecrement() {
        Database database = new Database();

        assertEquals(1, database.incr("counter"));
        assertEquals(2, database.incr("counter"));
        assertEquals(1, database.decr("counter"));
    }

    @Test
    public void testHashOperations() {
        Database database = new Database();

        database.hset("user", "name", "Carlos");

        assertEquals("Carlos", database.hget("user", "name"));
    }

    @Test
    public void testListOperations() {
        Database database = new Database();

        database.rpush("numbers", "one");
        database.rpush("numbers", "two");

        String[] results = database.lrange("numbers", 0, -1);

        assertArrayEquals(
                new String[]{"one", "two"},
                results
        );
    }

    @Test
    public void testTransactionAbort() {
        Database database = new Database();

        database.set("name", "Original");

        assertTrue(database.begin());

        database.set("name", "Changed");

        assertTrue(database.abort());

        assertEquals("Original", database.get("name"));
    }

    @Test
    public void testTransactionCommit() {
        Database database = new Database();

        assertTrue(database.begin());

        database.set("name", "Committed");

        assertTrue(database.commit());

        assertEquals("Committed", database.get("name"));
    }
}
