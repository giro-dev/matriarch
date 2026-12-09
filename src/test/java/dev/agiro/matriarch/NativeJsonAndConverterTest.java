package dev.agiro.matriarch;

import dev.agiro.matriarch.domain.model.Overrider;
import dev.agiro.matriarch.util.SimpleJsonParser;
import dev.agiro.matriarch.util.ValueConverter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Currency;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NativeJsonAndConverterTest {

    enum SampleStatus { ACTIVE, INACTIVE }

    @Test
    @DisplayName("SimpleJsonParser handles nested objects, arrays, escapes, unicode, numbers, booleans, and null")
    void parsesComplexJson() {
        String json = """
                {
                  "name": "Ada \\"Lovelace\\"\\nLine2\\u0021",
                  "age": 36,
                  "ratio": -12.5e2,
                  "active": true,
                  "deleted": false,
                  "optional": null,
                  "tags": ["math", "code"],
                  "nested": {
                    "items": [
                      { "id": 1, "label": "first" },
                      { "id": 2, "label": "second" }
                    ]
                  }
                }
                """;
        Map<String, Overrider> m = SimpleJsonParser.flatten(json);
        assertEquals("Ada \"Lovelace\"\nLine2!", m.get("name").value());
        assertEquals(Overrider.OverriderType.STRING, m.get("name").type());
        assertEquals("36", m.get("age").value());
        assertEquals(Overrider.OverriderType.OBJECT, m.get("age").type());
        assertEquals("-12.5e2", m.get("ratio").value());
        assertEquals("true", m.get("active").value());
        assertEquals("false", m.get("deleted").value());
        assertEquals(Overrider.OverriderType.NULL, m.get("optional").type());
        assertNull(m.get("optional").value());
        assertEquals("math", m.get("tags[0]").value());
        assertEquals("code", m.get("tags[1]").value());
        assertEquals("1", m.get("nested.items[0].id").value());
        assertEquals("second", m.get("nested.items[1].label").value());
    }

    @Test
    @DisplayName("SimpleJsonParser rejects malformed JSON and excessive nesting")
    void rejectsMalformedJson() {
        assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.flatten("{invalid}"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.flatten("{\"a\": 1} trailing"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.flatten("{\"a\": \"unterminated"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.flatten("[1, 2,]"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.flatten("{\"a\": 01}"));

        String deep = "[".repeat(140) + "]".repeat(140);
        assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.flatten(deep));
    }

    @Test
    @DisplayName("ValueConverter converts primitives, numbers, temporals, enums, UUID, and JDK types")
    void convertsStandardJavaTypes() {
        assertEquals(42, ValueConverter.convert("42", int.class));
        assertEquals(42, ValueConverter.convert("42", Integer.class));
        assertEquals(42L, ValueConverter.convert("42", long.class));
        assertEquals(3.14, ValueConverter.convert("3.14", double.class));
        assertEquals(1.5f, ValueConverter.convert("1.5", float.class));
        assertEquals((short) 7, ValueConverter.convert("7", short.class));
        assertEquals((byte) 3, ValueConverter.convert("3", byte.class));
        assertEquals(Boolean.TRUE, ValueConverter.convert("true", boolean.class));
        assertEquals('Z', ValueConverter.convert("Z", char.class));
        assertEquals(new BigDecimal("123.45"), ValueConverter.convert("123.45", BigDecimal.class));
        assertEquals(new BigInteger("99999999999999999999"), ValueConverter.convert("99999999999999999999", BigInteger.class));
        assertEquals(SampleStatus.ACTIVE, ValueConverter.convert("ACTIVE", SampleStatus.class));
        assertEquals(SampleStatus.INACTIVE, ValueConverter.convert(1, SampleStatus.class));
        assertEquals(SampleStatus.INACTIVE, ValueConverter.convert("1", SampleStatus.class));

        UUID uuid = UUID.randomUUID();
        assertEquals(uuid, ValueConverter.convert(uuid.toString(), UUID.class));

        LocalDate date = LocalDate.of(2026, 5, 10);
        assertEquals(date, ValueConverter.convert("2026-05-10", LocalDate.class));
        assertEquals(date, ValueConverter.convert("2026-05-10T14:30:00", LocalDate.class));
        assertEquals(date, ValueConverter.convert("2026-05-10T14:30:00Z", LocalDate.class));

        LocalDateTime dateTime = LocalDateTime.of(2026, 5, 10, 14, 30, 0);
        assertEquals(dateTime, ValueConverter.convert("2026-05-10T14:30:00", LocalDateTime.class));

        Instant instant = Instant.parse("2026-05-10T14:30:00Z");
        assertEquals(instant, ValueConverter.convert("2026-05-10T14:30:00Z", Instant.class));
        assertEquals(Instant.ofEpochSecond(1700000000L, 500_000_000L), ValueConverter.convert("1700000000.5", Instant.class));
        assertEquals(Instant.ofEpochSecond(1700000000L), ValueConverter.convert(1700000000L, Instant.class));
        assertEquals(Timestamp.from(instant), ValueConverter.convert("2026-05-10T14:30:00Z", Timestamp.class));
        assertEquals(Timestamp.from(instant), ValueConverter.convert("2026-05-10T14:30:00", Timestamp.class));
        assertEquals(new Timestamp(1700000000000L), ValueConverter.convert("1700000000000", Timestamp.class));
        assertEquals(Date.from(instant), ValueConverter.convert("2026-05-10T14:30:00Z", Date.class));

        assertEquals(URI.create("https://example.com"), ValueConverter.convert("https://example.com", URI.class));
        assertEquals(Currency.getInstance("EUR"), ValueConverter.convert("EUR", Currency.class));
        assertNull(ValueConverter.convert(null, String.class));
    }

    @Test
    @DisplayName("ValueConverter throws IllegalArgumentException on incompatible values")
    void rejectsIncompatibleConversion() {
        assertThrows(IllegalArgumentException.class, () -> ValueConverter.convert("not-a-number", Integer.class));
        assertThrows(IllegalArgumentException.class, () -> ValueConverter.convert("maybe", Boolean.class));
        assertThrows(IllegalArgumentException.class, () -> ValueConverter.convert("ab", Character.class));
    }
}
