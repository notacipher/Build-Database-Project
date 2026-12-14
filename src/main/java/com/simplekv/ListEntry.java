package com.simplekv;

public class ListEntry {
    String key;
    String[] values;
    int size;

    public ListEntry(String key) {
        this.key = key;
        this.values = new String[4];
        this.size = 0;
    }

    public void addFirst(String value) {
        if (size == values.length) {
            expand();
        }

        for (int i = size; i > 0; i--) {
            values[i] = values[i - 1];
        }

        values[0] = value;
        size++;
    }

    public void addLast(String value) {
        if (size == values.length) {
            expand();
        }

        values[size] = value;
        size++;
    }

    private void expand() {
        String[] newValues = new String[values.length * 2];

        for (int i = 0; i < size; i++) {
            newValues[i] = values[i];
        }

        values = newValues;
    }
}
