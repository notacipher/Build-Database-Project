package com.simplekv;

public class Database {

    // =========================
    // MAIN DATABASE STORAGE
    // =========================

    private KeyValue[] entries;
    private int size;

    private HashEntry[] hashes;
    private int hashSize;

    private ListEntry[] lists;
    private int listSize;

    // =========================
    // TRANSACTION STORAGE
    // =========================

    private KeyValue[] transactionEntries;
    private int transactionSize;

    private HashEntry[] transactionHashes;
    private int transactionHashSize;

    private ListEntry[] transactionLists;
    private int transactionListSize;

    private boolean transactionActive;

    public Database() {
        entries = new KeyValue[100];
        size = 0;

        hashes = new HashEntry[100];
        hashSize = 0;

        lists = new ListEntry[100];
        listSize = 0;

        transactionActive = false;
    }

    // =========================
    // KEY-VALUE METHODS
    // =========================

    private int findKey(
            KeyValue[] array, int arraySize, String key) {

        for (int i = 0; i < arraySize; i++) {
            if (array[i].key.equals(key)) {
                return i;
            }
        }

        return -1;
    }

    private void expandArray() {
        KeyValue[] newEntries =
                new KeyValue[entries.length * 2];

        for (int i = 0; i < size; i++) {
            newEntries[i] = entries[i];
        }

        entries = newEntries;
    }

    private void expandTransactionArray() {
        KeyValue[] newEntries =
                new KeyValue[transactionEntries.length * 2];

        for (int i = 0; i < transactionSize; i++) {
            newEntries[i] = transactionEntries[i];
        }

        transactionEntries = newEntries;
    }

    private int activeFind(String key) {
        if (transactionActive) {
            return findKey(
                    transactionEntries,
                    transactionSize,
                    key
            );
        }

        return findKey(entries, size, key);
    }

    public void set(String key, String value) {
        if (transactionActive) {
            int index = activeFind(key);

            if (index != -1) {
                transactionEntries[index].value = value;
                transactionEntries[index].expirationTime = 0;
            } else {
                if (transactionSize == transactionEntries.length) {
                    expandTransactionArray();
                }

                transactionEntries[transactionSize++] =
                        new KeyValue(key, value);
            }
        } else {
            setFromStorage(key, value);
            Storage.save("SET\t" + key + "\t" + value);
        }
    }

    public String get(String key) {
        removeExpiredKeys();

        int index = activeFind(key);

        if (index == -1) {
            return null;
        }

        return transactionActive
                ? transactionEntries[index].value
                : entries[index].value;
    }

    public void setFromStorage(String key, String value) {
        int index = findKey(entries, size, key);

        if (index != -1) {
            entries[index].value = value;
            entries[index].expirationTime = 0;
        } else {
            if (size == entries.length) {
                expandArray();
            }

            entries[size++] = new KeyValue(key, value);
        }
    }

    public boolean delete(String key) {
        if (transactionActive) {
            return deleteFromArray(
                    transactionEntries,
                    key,
                    true
            );
        }

        int index = findKey(entries, size, key);

        if (index == -1) {
            return false;
        }

        if (!Storage.save("DEL\t" + key)) {
            return false;
        }

        deleteFromStorage(key);
        return true;
    }

    private boolean deleteFromArray(
            KeyValue[] array,
            String key,
            boolean isTransaction) {

        int arraySize = isTransaction ? transactionSize : size;

        int index = findKey(array, arraySize, key);

        if (index == -1) {
            return false;
        }

        for (int i = index; i < arraySize - 1; i++) {
            array[i] = array[i + 1];
        }

        array[arraySize - 1] = null;

        if (isTransaction) {
            transactionSize--;
        } else {
            size--;
        }

        return true;
    }

    public boolean deleteFromStorage(String key) {
        return deleteFromArray(entries, key, false);
    }

    public boolean exists(String key) {
        removeExpiredKeys();
        return activeFind(key) != -1;
    }

    public String[] mget(String[] keys) {
        String[] results = new String[keys.length];

        for (int i = 0; i < keys.length; i++) {
            results[i] = get(keys[i]);
        }

        return results;
    }

    public void flushDB() {
        if (transactionActive) {
            transactionEntries = new KeyValue[100];
            transactionSize = 0;

            transactionHashes = new HashEntry[100];
            transactionHashSize = 0;

            transactionLists = new ListEntry[100];
            transactionListSize = 0;
        } else {
            if (Storage.save("FLUSHDB")) {
                clearFromStorage();
            }
        }
    }

    public void clearFromStorage() {
        entries = new KeyValue[100];
        size = 0;

        hashes = new HashEntry[100];
        hashSize = 0;

        lists = new ListEntry[100];
        listSize = 0;
    }

    public long incr(String key) {
        long value = 0;

        if (exists(key)) {
            value = Long.parseLong(get(key));
        }

        value++;
        set(key, String.valueOf(value));

        return value;
    }

    public long decr(String key) {
        long value = 0;

        if (exists(key)) {
            value = Long.parseLong(get(key));
        }

        value--;
        set(key, String.valueOf(value));

        return value;
    }

    // =========================
    // EXPIRATION METHODS
    // =========================

    public boolean expire(String key, long seconds) {
        removeExpiredKeys();

        if (transactionActive || seconds <= 0) {
            return false;
        }

        int index = findKey(entries, size, key);

        if (index == -1) {
            return false;
        }

        long expirationTime =
                System.currentTimeMillis() + seconds * 1000;

        if (!Storage.save(
                "EXPIRE\t" + key + "\t" + expirationTime)) {
            return false;
        }

        entries[index].expirationTime = expirationTime;
        return true;
    }

    public void expireFromStorage(
            String key, long expirationTime) {

        int index = findKey(entries, size, key);

        if (index != -1) {
            entries[index].expirationTime = expirationTime;
        }
    }

    public long ttl(String key) {
        removeExpiredKeys();

        if (transactionActive) {
            return -1;
        }

        int index = findKey(entries, size, key);

        if (index == -1) {
            return -2;
        }

        if (entries[index].expirationTime == 0) {
            return -1;
        }

        long remaining =
                entries[index].expirationTime
                - System.currentTimeMillis();

        return remaining <= 0 ? -2 : (remaining + 999) / 1000;
    }

    private void removeExpiredKeys() {
        if (transactionActive) {
            return;
        }

        long currentTime = System.currentTimeMillis();

        for (int i = 0; i < size; i++) {
            if (entries[i].expirationTime != 0
                    && entries[i].expirationTime <= currentTime) {

                String key = entries[i].key;

                if (Storage.save("DEL\t" + key)) {
                    deleteFromStorage(key);
                    i--;
                }
            }
        }
    }

    // =========================
    // RANGE METHOD
    // =========================

    public String[] range(String start, String end) {
        removeExpiredKeys();

        KeyValue[] array =
                transactionActive ? transactionEntries : entries;

        int arraySize =
                transactionActive ? transactionSize : size;

        String[] results = new String[arraySize];
        int count = 0;

        for (int i = 0; i < arraySize; i++) {
            String key = array[i].key;

            if (key.compareTo(start) >= 0
                    && key.compareTo(end) <= 0) {
                results[count++] = key;
            }
        }

        for (int i = 0; i < count - 1; i++) {
            for (int j = 0; j < count - i - 1; j++) {
                if (results[j].compareTo(results[j + 1]) > 0) {
                    String temp = results[j];
                    results[j] = results[j + 1];
                    results[j + 1] = temp;
                }
            }
        }

        String[] finalResults = new String[count];

        for (int i = 0; i < count; i++) {
            finalResults[i] = results[i];
        }

        return finalResults;
    }

    // =========================
    // HASH METHODS
    // =========================

    private HashEntry[] activeHashes() {
        return transactionActive ? transactionHashes : hashes;
    }

    private int activeHashSize() {
        return transactionActive
                ? transactionHashSize : hashSize;
    }

    private int findHashField(
            HashEntry[] array,
            int arraySize,
            String hashName,
            String field) {

        for (int i = 0; i < arraySize; i++) {
            if (array[i].hashName.equals(hashName)
                    && array[i].field.equals(field)) {
                return i;
            }
        }

        return -1;
    }

    private void expandHashes() {
        HashEntry[] newHashes =
                new HashEntry[hashes.length * 2];

        for (int i = 0; i < hashSize; i++) {
            newHashes[i] = hashes[i];
        }

        hashes = newHashes;
    }

    private void expandTransactionHashes() {
        HashEntry[] newHashes =
                new HashEntry[transactionHashes.length * 2];

        for (int i = 0; i < transactionHashSize; i++) {
            newHashes[i] = transactionHashes[i];
        }

        transactionHashes = newHashes;
    }

    public void hset(
            String hashName, String field, String value) {

        if (transactionActive) {
            hsetInTransaction(hashName, field, value);
        } else {
            if (Storage.save(
                    "HSET\t" + hashName + "\t" + field + "\t" + value)) {
                hsetFromStorage(hashName, field, value);
            }
        }
    }

    private void hsetInTransaction(
            String hashName, String field, String value) {

        int index = findHashField(
                transactionHashes,
                transactionHashSize,
                hashName,
                field
        );

        if (index != -1) {
            transactionHashes[index].value = value;
        } else {
            if (transactionHashSize == transactionHashes.length) {
                expandTransactionHashes();
            }

            transactionHashes[transactionHashSize++] =
                    new HashEntry(hashName, field, value);
        }
    }

    public void hsetFromStorage(
            String hashName, String field, String value) {

        int index = findHashField(
                hashes, hashSize, hashName, field
        );

        if (index != -1) {
            hashes[index].value = value;
        } else {
            if (hashSize == hashes.length) {
                expandHashes();
            }

            hashes[hashSize++] =
                    new HashEntry(hashName, field, value);
        }
    }

    public String hget(String hashName, String field) {
        HashEntry[] array = activeHashes();
        int arraySize = activeHashSize();

        int index = findHashField(
                array, arraySize, hashName, field
        );

        if (index == -1) {
            return null;
        }

        return array[index].value;
    }

    public String[] hgetAll(String hashName) {
        HashEntry[] array = activeHashes();
        int arraySize = activeHashSize();

        int count = 0;

        for (int i = 0; i < arraySize; i++) {
            if (array[i].hashName.equals(hashName)) {
                count++;
            }
        }

        String[] results = new String[count];
        int position = 0;

        for (int i = 0; i < arraySize; i++) {
            if (array[i].hashName.equals(hashName)) {
                results[position++] =
                        array[i].field + " " + array[i].value;
            }
        }

        return results;
    }

    // =========================
    // LIST METHODS
    // =========================

    private ListEntry[] activeLists() {
        return transactionActive ? transactionLists : lists;
    }

    private int activeListSize() {
        return transactionActive
                ? transactionListSize : listSize;
    }

    private int findList(
            ListEntry[] array, int arraySize, String key) {

        for (int i = 0; i < arraySize; i++) {
            if (array[i].key.equals(key)) {
                return i;
            }
        }

        return -1;
    }

    private void expandLists() {
        ListEntry[] newLists =
                new ListEntry[lists.length * 2];

        for (int i = 0; i < listSize; i++) {
            newLists[i] = lists[i];
        }

        lists = newLists;
    }

    private void expandTransactionLists() {
        ListEntry[] newLists =
                new ListEntry[transactionLists.length * 2];

        for (int i = 0; i < transactionListSize; i++) {
            newLists[i] = transactionLists[i];
        }

        transactionLists = newLists;
    }

    private ListEntry getOrCreateList(String key) {
        int index = findList(lists, listSize, key);

        if (index != -1) {
            return lists[index];
        }

        if (listSize == lists.length) {
            expandLists();
        }

        ListEntry newList = new ListEntry(key);
        lists[listSize++] = newList;

        return newList;
    }

    private ListEntry getOrCreateTransactionList(String key) {
        int index = findList(
                transactionLists,
                transactionListSize,
                key
        );

        if (index != -1) {
            return transactionLists[index];
        }

        if (transactionListSize == transactionLists.length) {
            expandTransactionLists();
        }

        ListEntry newList = new ListEntry(key);
        transactionLists[transactionListSize++] = newList;

        return newList;
    }

    public void lpush(String key, String value) {
        if (transactionActive) {
            getOrCreateTransactionList(key).addFirst(value);
        } else {
            if (Storage.save("LPUSH\t" + key + "\t" + value)) {
                lpushFromStorage(key, value);
            }
        }
    }

    public void lpushFromStorage(String key, String value) {
        getOrCreateList(key).addFirst(value);
    }

    public void rpush(String key, String value) {
        if (transactionActive) {
            getOrCreateTransactionList(key).addLast(value);
        } else {
            if (Storage.save("RPUSH\t" + key + "\t" + value)) {
                rpushFromStorage(key, value);
            }
        }
    }

    public void rpushFromStorage(String key, String value) {
        getOrCreateList(key).addLast(value);
    }

    public String[] lrange(String key, int start, int stop) {
        ListEntry[] array = activeLists();
        int arraySize = activeListSize();

        int index = findList(array, arraySize, key);

        if (index == -1) {
            return new String[0];
        }

        ListEntry list = array[index];

        if (start < 0) {
            start += list.size;
        }

        if (stop < 0) {
            stop += list.size;
        }

        if (start < 0) {
            start = 0;
        }

        if (stop >= list.size) {
            stop = list.size - 1;
        }

        if (start >= list.size || start > stop) {
            return new String[0];
        }

        String[] results = new String[stop - start + 1];

        for (int i = start; i <= stop; i++) {
            results[i - start] = list.values[i];
        }

        return results;
    }

    // =========================
    // TRANSACTION METHODS
    // =========================

    public boolean begin() {
        if (transactionActive) {
            return false;
        }

        // Copy key-value entries.
        transactionEntries = new KeyValue[entries.length];
        transactionSize = size;

        for (int i = 0; i < size; i++) {
            KeyValue original = entries[i];

            KeyValue copy = new KeyValue(
                    original.key,
                    original.value
            );

            copy.expirationTime = original.expirationTime;
            transactionEntries[i] = copy;
        }

        // Copy hashes.
        transactionHashes = new HashEntry[hashes.length];
        transactionHashSize = hashSize;

        for (int i = 0; i < hashSize; i++) {
            HashEntry original = hashes[i];

            transactionHashes[i] = new HashEntry(
                    original.hashName,
                    original.field,
                    original.value
            );
        }

        // Copy lists.
        transactionLists = new ListEntry[lists.length];
        transactionListSize = listSize;

        for (int i = 0; i < listSize; i++) {
            ListEntry original = lists[i];

            ListEntry copy = new ListEntry(original.key);

            for (int j = 0; j < original.size; j++) {
                copy.addLast(original.values[j]);
            }

            transactionLists[i] = copy;
        }

        transactionActive = true;

        return true;
    }

    public boolean commit() {
        if (!transactionActive) {
            return false;
        }

        /*
         * Write the transaction to the append-only log.
         * The transaction is not applied to the main database
         * unless every record, including TXCOMMIT, is saved.
         */

        if (!Storage.save("TXBEGIN")) {
            return false;
        }

        if (!Storage.save("FLUSHDB")) {
            return false;
        }

        // Save key-value entries.
        for (int i = 0; i < transactionSize; i++) {
            KeyValue entry = transactionEntries[i];

            if (!Storage.save(
                    "SET\t" + entry.key + "\t" + entry.value)) {
                return false;
            }

            if (entry.expirationTime != 0) {
                if (!Storage.save(
                        "EXPIRE\t" + entry.key
                        + "\t" + entry.expirationTime)) {
                    return false;
                }
            }
        }

        // Save hash entries.
        for (int i = 0; i < transactionHashSize; i++) {
            HashEntry entry = transactionHashes[i];

            if (!Storage.save(
                    "HSET\t" + entry.hashName
                    + "\t" + entry.field
                    + "\t" + entry.value)) {
                return false;
            }
        }

        // Save lists in their existing order.
        // RPUSH reconstructs the same order during replay.
        for (int i = 0; i < transactionListSize; i++) {
            ListEntry list = transactionLists[i];

            for (int j = 0; j < list.size; j++) {
                if (!Storage.save(
                        "RPUSH\t" + list.key
                        + "\t" + list.values[j])) {
                    return false;
                }
            }
        }

        // This marker confirms that the transaction is complete.
        if (!Storage.save("TXCOMMIT")) {
            return false;
        }

        // Only now replace the main database with transaction data.
        entries = transactionEntries;
        size = transactionSize;

        hashes = transactionHashes;
        hashSize = transactionHashSize;

        lists = transactionLists;
        listSize = transactionListSize;

        // End the transaction.
        transactionEntries = null;
        transactionSize = 0;

        transactionHashes = null;
        transactionHashSize = 0;

        transactionLists = null;
        transactionListSize = 0;

        transactionActive = false;

        return true;
    }

    public boolean abort() {
        if (!transactionActive) {
            return false;
        }

        transactionEntries = null;
        transactionSize = 0;

        transactionHashes = null;
        transactionHashSize = 0;

        transactionLists = null;
        transactionListSize = 0;

        transactionActive = false;

        return true;
    }
}
