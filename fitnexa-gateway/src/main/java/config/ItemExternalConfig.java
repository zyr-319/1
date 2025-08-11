
package com.fitnexa.config;

import java.io.IOException;

public interface ItemExternalConfig {

    void add(String key, String value) throws IOException;

    String get(String key) throws IOException;

    default String get(String key, String defaultValue) {
        String value = null;
        try {
            value = get(key);
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (value != null) {
            return value;
        }
        return defaultValue;
    }
}
