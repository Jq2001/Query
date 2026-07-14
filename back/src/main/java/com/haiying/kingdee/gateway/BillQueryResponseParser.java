package com.haiying.kingdee.gateway;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Normalizes bill-query response shapes used by different Kingdee versions. */
@Component
public class BillQueryResponseParser {

    private final Gson gson;

    public BillQueryResponseParser(Gson gson) {
        this.gson = gson;
    }

    public List<List<Object>> parse(String responseJson, List<String> fieldKeys) {
        if (responseJson == null || responseJson.trim().isEmpty()) {
            return new ArrayList<List<Object>>();
        }

        JsonElement root = JsonParser.parseString(responseJson.trim());
        if (root.isJsonPrimitive() && root.getAsJsonPrimitive().isString()) {
            rejectTextError(root.getAsString());
            root = JsonParser.parseString(root.getAsString());
        }
        rejectStructuredError(root);
        if (root.isJsonObject()) {
            JsonElement nested = firstPresent(root.getAsJsonObject(), "data", "result", "rows");
            if (nested != null) {
                root = nested;
            }
        }
        if (!root.isJsonArray()) {
            throw new IllegalArgumentException("Kingdee bill-query response is not a JSON array");
        }

        List<List<Object>> rows = new ArrayList<List<Object>>();
        for (JsonElement row : root.getAsJsonArray()) {
            if (row == null || row.isJsonNull()) {
                continue;
            }
            if (row.isJsonObject()) {
                rows.add(namedRow(row.getAsJsonObject(), fieldKeys));
            } else if (row.isJsonArray()) {
                rows.add(arrayRow(row.getAsJsonArray(), fieldKeys));
            } else {
                throw new IllegalArgumentException("Unsupported Kingdee bill-query row type");
            }
        }
        return rows;
    }

    private void rejectStructuredError(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            rejectTextError(element.getAsString());
            return;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                rejectStructuredError(child);
            }
            return;
        }
        if (!element.isJsonObject()) {
            return;
        }

        JsonObject object = element.getAsJsonObject();
        JsonElement success = findIgnoreCase(object, "IsSuccess");
        boolean hasErrorDetails = findIgnoreCase(object, "ErrorCode") != null
                || findIgnoreCase(object, "Errors") != null
                || findIgnoreCase(object, "Message") != null;
        if (success != null && success.isJsonPrimitive()
                && !success.getAsBoolean() && hasErrorDetails) {
            String message = firstMessage(object);
            throw new IllegalArgumentException(
                    message.isEmpty() ? "Kingdee query returned IsSuccess=false" : message
            );
        }
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            rejectStructuredError(entry.getValue());
        }
    }

    private void rejectTextError(String value) {
        if (value != null && value.contains("IsSuccess=false")) {
            throw new IllegalArgumentException(value);
        }
    }

    private String firstMessage(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return "";
        }
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            JsonElement message = findIgnoreCase(object, "Message");
            if (message != null && message.isJsonPrimitive()) {
                return message.getAsString();
            }
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                String nested = firstMessage(entry.getValue());
                if (!nested.isEmpty()) {
                    return nested;
                }
            }
        } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                String nested = firstMessage(child);
                if (!nested.isEmpty()) {
                    return nested;
                }
            }
        }
        return "";
    }

    private List<Object> namedRow(JsonObject object, List<String> fieldKeys) {
        List<Object> row = new ArrayList<Object>();
        for (String fieldKey : fieldKeys) {
            row.add(javaValue(findIgnoreCase(object, fieldKey)));
        }
        return row;
    }

    private List<Object> arrayRow(JsonArray array, List<String> fieldKeys) {
        if (isKeyValueRow(array)) {
            Map<String, JsonElement> values = new LinkedHashMap<String, JsonElement>();
            for (JsonElement cell : array) {
                JsonObject object = cell.getAsJsonObject();
                String key = findIgnoreCase(object, "Key").getAsString();
                values.put(key, findIgnoreCase(object, "Value"));
            }
            List<Object> row = new ArrayList<Object>();
            for (String fieldKey : fieldKeys) {
                row.add(javaValue(findIgnoreCase(values, fieldKey)));
            }
            return row;
        }

        List<Object> row = new ArrayList<Object>();
        for (JsonElement cell : array) {
            row.add(javaValue(cell));
        }
        return row;
    }

    private boolean isKeyValueRow(JsonArray array) {
        if (array.size() == 0) {
            return false;
        }
        for (JsonElement cell : array) {
            if (!cell.isJsonObject()
                    || findIgnoreCase(cell.getAsJsonObject(), "Key") == null
                    || findIgnoreCase(cell.getAsJsonObject(), "Value") == null) {
                return false;
            }
        }
        return true;
    }

    private Object javaValue(JsonElement value) {
        if (value == null || value.isJsonNull()) {
            return null;
        }
        if (value.isJsonPrimitive()) {
            JsonPrimitive primitive = value.getAsJsonPrimitive();
            if (primitive.isBoolean()) {
                return primitive.getAsBoolean();
            }
            if (primitive.isString()) {
                return primitive.getAsString();
            }
            if (primitive.isNumber()) {
                BigDecimal number = primitive.getAsBigDecimal();
                try {
                    return number.longValueExact();
                } catch (ArithmeticException ignored) {
                    return number;
                }
            }
        }
        if (value.isJsonObject()) {
            JsonObject object = value.getAsJsonObject();
            JsonElement key = findIgnoreCase(object, "Key");
            JsonElement localizedValue = findIgnoreCase(object, "Value");
            if (key != null && localizedValue != null && object.size() <= 3) {
                return javaValue(localizedValue);
            }
        }
        return gson.fromJson(value, Object.class);
    }

    private JsonElement firstPresent(JsonObject object, String... names) {
        for (String name : names) {
            JsonElement value = findIgnoreCase(object, name);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private JsonElement findIgnoreCase(JsonObject object, String key) {
        if (object.has(key)) {
            return object.get(key);
        }
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private JsonElement findIgnoreCase(Map<String, JsonElement> values, String key) {
        JsonElement exact = values.get(key);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
