package dev.agiro.matriarch.util;

import dev.agiro.matriarch.domain.model.Overrider;

import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight, zero-dependency RFC 8259 JSON parser that flattens JSON documents
 * directly into Matriarch field override coordinates ({@code a.b} and {@code items[0]}).
 */
public final class SimpleJsonParser {

    private static final int MAX_DEPTH = 128;

    private final String input;
    private final int length;
    private int pos;

    private SimpleJsonParser(String input) {
        this.input = input;
        this.length = input.length();
        this.pos = 0;
    }

    /**
     * Parses a JSON string and flattens all leaf values into a coordinate-to-Overrider map.
     *
     * @param json JSON text
     * @return map of field coordinates to {@link Overrider}
     * @throws IllegalArgumentException if the input is not valid JSON
     */
    public static Map<String, Overrider> flatten(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        SimpleJsonParser parser = new SimpleJsonParser(json);
        Map<String, Overrider> out = new HashMap<>();
        parser.skipWhitespace();
        parser.parseValue("", out, 0);
        parser.skipWhitespace();
        if (parser.pos < parser.length) {
            throw parser.error("Unexpected trailing character '" + parser.input.charAt(parser.pos) + "'");
        }
        return out;
    }

    private void parseValue(String path, Map<String, Overrider> out, int depth) {
        if (depth > MAX_DEPTH) {
            throw error("JSON nesting depth exceeds maximum of " + MAX_DEPTH);
        }
        skipWhitespace();
        if (pos >= length) {
            throw error("Unexpected end of JSON input");
        }
        char c = input.charAt(pos);
        switch (c) {
            case '{' -> parseObject(path, out, depth + 1);
            case '[' -> parseArray(path, out, depth + 1);
            case '"' -> {
                String value = parseString();
                out.put(path, new Overrider(value, Overrider.OverriderType.STRING));
            }
            case 't' -> {
                expectLiteral("true");
                out.put(path, new Overrider("true", Overrider.OverriderType.OBJECT));
            }
            case 'f' -> {
                expectLiteral("false");
                out.put(path, new Overrider("false", Overrider.OverriderType.OBJECT));
            }
            case 'n' -> {
                expectLiteral("null");
                out.put(path, Overrider.nullValue());
            }
            default -> {
                if (c == '-' || (c >= '0' && c <= '9')) {
                    String num = parseNumber();
                    out.put(path, new Overrider(num, Overrider.OverriderType.OBJECT));
                } else {
                    throw error("Unexpected character '" + c + "'");
                }
            }
        }
    }

    private void parseObject(String path, Map<String, Overrider> out, int depth) {
        pos++; // consume '{'
        skipWhitespace();
        if (pos < length && input.charAt(pos) == '}') {
            pos++;
            return;
        }
        while (true) {
            skipWhitespace();
            if (pos >= length || input.charAt(pos) != '"') {
                throw error("Expected string key in object");
            }
            String key = parseString();
            skipWhitespace();
            if (pos >= length || input.charAt(pos) != ':') {
                throw error("Expected ':' after object key '" + key + "'");
            }
            pos++; // consume ':'
            String childPath = path.isEmpty() ? key : path + "." + key;
            parseValue(childPath, out, depth);
            skipWhitespace();
            if (pos >= length) {
                throw error("Unterminated object");
            }
            char next = input.charAt(pos);
            if (next == '}') {
                pos++;
                return;
            }
            if (next != ',') {
                throw error("Expected ',' or '}' in object, found '" + next + "'");
            }
            pos++; // consume ','
        }
    }

    private void parseArray(String path, Map<String, Overrider> out, int depth) {
        pos++; // consume '['
        skipWhitespace();
        if (pos < length && input.charAt(pos) == ']') {
            pos++;
            return;
        }
        int index = 0;
        while (true) {
            String childPath = path + "[" + index + "]";
            parseValue(childPath, out, depth);
            index++;
            skipWhitespace();
            if (pos >= length) {
                throw error("Unterminated array");
            }
            char next = input.charAt(pos);
            if (next == ']') {
                pos++;
                return;
            }
            if (next != ',') {
                throw error("Expected ',' or ']' in array, found '" + next + "'");
            }
            pos++; // consume ','
        }
    }

    private String parseString() {
        pos++; // consume opening '"'
        StringBuilder sb = new StringBuilder();
        while (pos < length) {
            char c = input.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\') {
                if (pos >= length) {
                    throw error("Unterminated escape sequence in string");
                }
                char esc = input.charAt(pos++);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> sb.append(parseUnicodeEscape());
                    default -> throw error("Invalid escape character '\\" + esc + "'");
                }
            } else if (c < 0x20) {
                throw error("Unescaped control character in string");
            } else {
                sb.append(c);
            }
        }
        throw error("Unterminated string literal");
    }

    private char parseUnicodeEscape() {
        if (pos + 4 > length) {
            throw error("Incomplete unicode escape sequence");
        }
        int code = 0;
        for (int i = 0; i < 4; i++) {
            char h = input.charAt(pos++);
            int digit = Character.digit(h, 16);
            if (digit < 0) {
                throw error("Invalid hex digit '" + h + "' in unicode escape");
            }
            code = (code << 4) | digit;
        }
        return (char) code;
    }

    private String parseNumber() {
        int start = pos;
        if (input.charAt(pos) == '-') {
            pos++;
            if (pos >= length) {
                throw error("Expected digit after '-'");
            }
        }
        char first = input.charAt(pos);
        if (first == '0') {
            pos++;
        } else if (first >= '1' && first <= '9') {
            pos++;
            while (pos < length && isDigit(input.charAt(pos))) {
                pos++;
            }
        } else {
            throw error("Invalid number");
        }
        if (pos < length && input.charAt(pos) == '.') {
            pos++;
            if (pos >= length || !isDigit(input.charAt(pos))) {
                throw error("Expected digit after decimal point");
            }
            while (pos < length && isDigit(input.charAt(pos))) {
                pos++;
            }
        }
        if (pos < length && (input.charAt(pos) == 'e' || input.charAt(pos) == 'E')) {
            pos++;
            if (pos < length && (input.charAt(pos) == '+' || input.charAt(pos) == '-')) {
                pos++;
            }
            if (pos >= length || !isDigit(input.charAt(pos))) {
                throw error("Expected digit in exponent");
            }
            while (pos < length && isDigit(input.charAt(pos))) {
                pos++;
            }
        }
        return input.substring(start, pos);
    }

    private void expectLiteral(String literal) {
        if (!input.startsWith(literal, pos)) {
            throw error("Expected '" + literal + "'");
        }
        pos += literal.length();
    }

    private void skipWhitespace() {
        while (pos < length) {
            char c = input.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                pos++;
            } else {
                break;
            }
        }
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " at position " + pos);
    }
}
