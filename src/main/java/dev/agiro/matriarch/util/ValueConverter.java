package dev.agiro.matriarch.util;

import java.io.File;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Currency;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Pure-Java value converter for coercing override/pattern values (typically Strings or Numbers)
 * into target Java field types without requiring external serialization libraries.
 */
public final class ValueConverter {

    private ValueConverter() {
    }

    /**
     * Converts {@code value} to the requested {@code targetType}.
     *
     * @param value      source value (may be {@code null})
     * @param targetType target class (primitive or reference type)
     * @return converted value
     * @throws IllegalArgumentException if the value cannot be converted to {@code targetType}
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object convert(Object value, Class<?> targetType) {
        if (value == null) {
            return null;
        }
        Class<?> boxedTarget = box(targetType);
        if (boxedTarget.isInstance(value)) {
            return value;
        }

        if (boxedTarget == String.class || boxedTarget == CharSequence.class) {
            return value.toString();
        }
        if (boxedTarget == Boolean.class) {
            return toBoolean(value);
        }
        if (boxedTarget == Character.class) {
            return toCharacter(value);
        }
        if (boxedTarget == Byte.class) {
            return toByte(value);
        }
        if (boxedTarget == Short.class) {
            return toShort(value);
        }
        if (boxedTarget == Integer.class) {
            return toInteger(value);
        }
        if (boxedTarget == Long.class) {
            return toLong(value);
        }
        if (boxedTarget == Float.class) {
            return toFloat(value);
        }
        if (boxedTarget == Double.class) {
            return toDouble(value);
        }
        if (boxedTarget == BigDecimal.class) {
            return toBigDecimal(value);
        }
        if (boxedTarget == BigInteger.class) {
            return toBigInteger(value);
        }
        if (boxedTarget == UUID.class) {
            return UUID.fromString(value.toString().trim());
        }
        if (boxedTarget.isEnum()) {
            return toEnum(value, (Class<? extends Enum>) boxedTarget);
        }
        if (boxedTarget == Instant.class) {
            return toInstant(value);
        }
        if (boxedTarget == LocalDate.class) {
            return toLocalDate(value);
        }
        if (boxedTarget == LocalDateTime.class) {
            return toLocalDateTime(value);
        }
        if (boxedTarget == LocalTime.class) {
            return LocalTime.parse(value.toString().trim());
        }
        if (boxedTarget == OffsetDateTime.class) {
            return OffsetDateTime.parse(value.toString().trim());
        }
        if (boxedTarget == ZonedDateTime.class) {
            return ZonedDateTime.parse(value.toString().trim());
        }
        if (boxedTarget == Duration.class) {
            return Duration.parse(value.toString().trim());
        }
        if (boxedTarget == Period.class) {
            return Period.parse(value.toString().trim());
        }
        if (boxedTarget == Timestamp.class) {
            return toTimestamp(value);
        }
        if (boxedTarget == java.sql.Date.class) {
            return toSqlDate(value);
        }
        if (boxedTarget == Date.class) {
            return toUtilDate(value);
        }
        if (boxedTarget == URI.class) {
            return URI.create(value.toString().trim());
        }
        if (boxedTarget == URL.class) {
            try {
                return URI.create(value.toString().trim()).toURL();
            } catch (MalformedURLException e) {
                throw new IllegalArgumentException("Invalid URL: " + value, e);
            }
        }
        if (boxedTarget == Path.class) {
            return Path.of(value.toString().trim());
        }
        if (boxedTarget == File.class) {
            return new File(value.toString().trim());
        }
        if (boxedTarget == Currency.class) {
            return Currency.getInstance(value.toString().trim());
        }
        if (boxedTarget == Locale.class) {
            return Locale.forLanguageTag(value.toString().trim());
        }
        if (boxedTarget == Pattern.class) {
            return Pattern.compile(value.toString());
        }

        throw new IllegalArgumentException(
                "Cannot convert value of type " + value.getClass().getName() + " to " + targetType.getName());
    }

    private static Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == double.class) return Double.class;
        if (type == float.class) return Float.class;
        if (type == boolean.class) return Boolean.class;
        if (type == char.class) return Character.class;
        if (type == byte.class) return Byte.class;
        if (type == short.class) return Short.class;
        return type;
    }

    private static Boolean toBoolean(Object value) {
        if (value instanceof Number n) {
            return n.intValue() != 0;
        }
        String s = value.toString().trim();
        if ("true".equalsIgnoreCase(s)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(s)) return Boolean.FALSE;
        throw new IllegalArgumentException("Cannot convert '" + value + "' to Boolean");
    }

    private static Character toCharacter(Object value) {
        if (value instanceof Number n) {
            return (char) n.intValue();
        }
        String s = value.toString();
        if (s.length() == 1) {
            return s.charAt(0);
        }
        throw new IllegalArgumentException("Cannot convert '" + value + "' to Character");
    }

    private static Byte toByte(Object value) {
        if (value instanceof Number n) return n.byteValue();
        return Byte.valueOf(value.toString().trim());
    }

    private static Short toShort(Object value) {
        if (value instanceof Number n) return n.shortValue();
        return Short.valueOf(value.toString().trim());
    }

    private static Integer toInteger(Object value) {
        if (value instanceof Number n) return n.intValue();
        return Integer.valueOf(value.toString().trim());
    }

    private static Long toLong(Object value) {
        if (value instanceof Number n) return n.longValue();
        return Long.valueOf(value.toString().trim());
    }

    private static Float toFloat(Object value) {
        if (value instanceof Number n) return n.floatValue();
        return Float.valueOf(value.toString().trim());
    }

    private static Double toDouble(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        return Double.valueOf(value.toString().trim());
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof BigInteger bi) return new BigDecimal(bi);
        if (value instanceof Number n) return new BigDecimal(n.toString());
        return new BigDecimal(value.toString().trim());
    }

    private static BigInteger toBigInteger(Object value) {
        if (value instanceof BigInteger bi) return bi;
        if (value instanceof BigDecimal bd) return bd.toBigIntegerExact();
        if (value instanceof Number n) return BigInteger.valueOf(n.longValue());
        return new BigInteger(value.toString().trim());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Enum<?> toEnum(Object value, Class<? extends Enum> enumType) {
        if (value instanceof Number n) {
            return enumByOrdinal(n.intValue(), enumType);
        }
        String s = value.toString().trim();
        try {
            return Enum.valueOf(enumType, s);
        } catch (IllegalArgumentException e) {
            try {
                return enumByOrdinal(Integer.parseInt(s), enumType);
            } catch (NumberFormatException ignored) {
                throw e;
            }
        }
    }

    @SuppressWarnings("rawtypes")
    private static Enum<?> enumByOrdinal(int ordinal, Class<? extends Enum> enumType) {
        Enum<?>[] constants = enumType.getEnumConstants();
        if (ordinal >= 0 && ordinal < constants.length) {
            return constants[ordinal];
        }
        throw new IllegalArgumentException("Enum ordinal " + ordinal + " out of range for " + enumType.getName());
    }

    private static Instant toInstant(Object value) {
        if (value instanceof Timestamp ts) return ts.toInstant();
        if (value instanceof Date d) return d.toInstant();
        if (value instanceof Number n) {
            return epochSecondsToInstant(toBigDecimal(n));
        }
        String s = value.toString().trim();
        try {
            return Instant.parse(s);
        } catch (Exception ignored) {
            return epochSecondsToInstant(new BigDecimal(s));
        }
    }

    private static Instant epochSecondsToInstant(BigDecimal epochSeconds) {
        BigInteger seconds = epochSeconds.toBigInteger();
        BigDecimal fractional = epochSeconds.subtract(new BigDecimal(seconds));
        long nanos = fractional.movePointRight(9).longValue();
        return Instant.ofEpochSecond(seconds.longValueExact(), nanos);
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDateTime ldt) return ldt.toLocalDate();
        if (value instanceof OffsetDateTime odt) return odt.toLocalDate();
        if (value instanceof ZonedDateTime zdt) return zdt.toLocalDate();
        if (value instanceof java.sql.Date d) return d.toLocalDate();
        if (value instanceof Date d) return d.toInstant().atOffset(ZoneOffset.UTC).toLocalDate();
        String s = value.toString().trim();
        try {
            return LocalDate.parse(s);
        } catch (Exception ignored) {
            try {
                return LocalDateTime.parse(s).toLocalDate();
            } catch (Exception ignored2) {
                try {
                    return OffsetDateTime.parse(s).toLocalDate();
                } catch (Exception ignored3) {
                    return Instant.parse(s).atOffset(ZoneOffset.UTC).toLocalDate();
                }
            }
        }
    }

    private static LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDate ld) return ld.atStartOfDay();
        if (value instanceof Timestamp ts) return ts.toLocalDateTime();
        if (value instanceof Instant inst) return LocalDateTime.ofInstant(inst, ZoneOffset.UTC);
        return LocalDateTime.parse(value.toString().trim());
    }

    private static Timestamp toTimestamp(Object value) {
        if (value instanceof Instant inst) return Timestamp.from(inst);
        if (value instanceof LocalDateTime ldt) return Timestamp.from(ldt.toInstant(ZoneOffset.UTC));
        if (value instanceof Date d) return new Timestamp(d.getTime());
        if (value instanceof Number n) return new Timestamp(n.longValue());
        String s = value.toString().trim();
        try {
            return Timestamp.from(Instant.parse(s));
        } catch (Exception ignored) {
            try {
                return Timestamp.from(OffsetDateTime.parse(s).toInstant());
            } catch (Exception ignored2) {
                try {
                    return Timestamp.from(LocalDateTime.parse(s).toInstant(ZoneOffset.UTC));
                } catch (Exception ignored3) {
                    try {
                        return new Timestamp(Long.parseLong(s));
                    } catch (NumberFormatException ignored4) {
                        return Timestamp.valueOf(s);
                    }
                }
            }
        }
    }

    private static java.sql.Date toSqlDate(Object value) {
        if (value instanceof LocalDate ld) return java.sql.Date.valueOf(ld);
        if (value instanceof Date d) return new java.sql.Date(d.getTime());
        return java.sql.Date.valueOf(LocalDate.parse(value.toString().trim()));
    }

    private static Date toUtilDate(Object value) {
        if (value instanceof Instant inst) return Date.from(inst);
        if (value instanceof LocalDate ld) return Date.from(ld.atStartOfDay(ZoneOffset.UTC).toInstant());
        if (value instanceof LocalDateTime ldt) return Date.from(ldt.toInstant(ZoneOffset.UTC));
        if (value instanceof Number n) return new Date(n.longValue());
        String s = value.toString().trim();
        try {
            return Date.from(Instant.parse(s));
        } catch (Exception ignored) {
            try {
                return Date.from(LocalDate.parse(s).atStartOfDay(ZoneOffset.UTC).toInstant());
            } catch (Exception ignored2) {
                return Date.from(LocalDateTime.parse(s).toInstant(ZoneOffset.UTC));
            }
        }
    }
}
