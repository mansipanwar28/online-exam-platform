package com.exam.util;

import java.util.Collection;
import java.util.function.Function;

public final class JsonUtil {
    private JsonUtil() {
    }

    public static String quote(String value) {
        if (value == null) {
            return "null";
        }
        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }

    public static String bool(boolean value) {
        return value ? "true" : "false";
    }

    public static <T> String array(Collection<T> items, Function<T, String> mapper) {
        StringBuilder builder = new StringBuilder("[");
        boolean first = true;
        for (T item : items) {
            if (!first) {
                builder.append(',');
            }
            builder.append(mapper.apply(item));
            first = false;
        }
        builder.append(']');
        return builder.toString();
    }
}
