package com.stockrecommendation.common.config;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.exc.InvalidFormatException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

/**
 * Deserializes ISO-8601 timestamps into {@link Instant}, accepting both offset-qualified
 * timestamps (e.g. {@code 2026-12-02T10:30:00Z}) and local date-times assumed UTC
 * (e.g. {@code 2026-12-02T10:30:00}).
 */
public class FlexibleInstantDeserializer extends ValueDeserializer<Instant> {

    @Override
    public Instant deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
        if (parser.currentToken() == JsonToken.VALUE_NULL) {
            return null;
        }
        if (parser.currentToken() != JsonToken.VALUE_STRING) {
            throw InvalidFormatException.from(
                    parser,
                    "Expected ISO-8601 date-time string",
                    parser.getValueAsString(),
                    Instant.class
            );
        }

        String raw = parser.getString();
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();

        try {
            return Instant.parse(trimmed);
        } catch (DateTimeParseException ignored) {
            // Fall through to offset and local date-time parsing
        }

        try {
            return OffsetDateTime.parse(trimmed).toInstant();
        } catch (DateTimeParseException ignored) {
            // Fall through to local date-time parsing
        }

        try {
            return LocalDateTime.parse(trimmed).toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ex) {
            throw InvalidFormatException.from(
                    parser,
                    "Invalid ISO-8601 timestamp. Expected format like '2026-12-02T10:30:00' or '2026-12-02T10:30:00Z'",
                    trimmed,
                    Instant.class
            );
        }
    }
}
