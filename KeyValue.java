package com.simplekv;

public class KeyValue {

    String key;
    String value;
    long expirationTime;

    public KeyValue(String key, String value) {
        this.key = key;
        this.value = value;
        this.expirationTime = 0;
    }
}

