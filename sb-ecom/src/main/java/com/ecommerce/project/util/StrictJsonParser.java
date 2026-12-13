package com.ecommerce.project.util;

import com.ecommerce.project.exceptions.V1ApiException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Iterator;
import java.util.Set;

@Component
public class StrictJsonParser {

    private final ObjectMapper strictMapper;

    public StrictJsonParser() {
        this.strictMapper = new ObjectMapper();
        this.strictMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
    }

    public JsonNode parseObject(String rawJson, Set<String> allowedFields) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Request body is required.");
        }
        try {
            JsonNode node = strictMapper.readTree(rawJson);
            if (node == null || !node.isObject()) {
                throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Request body must be a JSON object.");
            }
            Iterator<String> names = node.fieldNames();
            while (names.hasNext()) {
                String field = names.next();
                if (!allowedFields.contains(field)) {
                    throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Unknown or disallowed field: " + field);
                }
            }
            return node;
        } catch (V1ApiException e) {
            throw e;
        } catch (UnrecognizedPropertyException e) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Unknown or disallowed field in request body.");
        } catch (Exception e) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Malformed JSON request body.");
        }
    }

    public static String moneyString(BigDecimal value) {
        BigDecimal safe = value != null ? value : BigDecimal.ZERO;
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String utcIso(Instant instant) {
        return instant != null ? instant.truncatedTo(ChronoUnit.SECONDS).toString() : null;
    }
}
