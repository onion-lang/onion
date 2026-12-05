package onion;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight JSON parser and serializer for Onion programs.
 * No external dependencies - completely self-contained.
 *
 * JSON values are represented as:
 * - JSON object: LinkedHashMap<String, Object>
 * - JSON array: ArrayList<Object>
 * - JSON string: String
 * - JSON number (integer): Long
 * - JSON number (floating-point): Double
 * - JSON boolean: Boolean
 * - JSON null: null
 *
 * Usage:
 *   import static onion.Json::*
 *
 *   Object data = parse("{\"name\": \"John\", \"age\": 30}")
 *   String json = stringify(data)
 */
public final class Json {
    private Json() {} // Prevent instantiation

    // ========== Exceptions ==========

    /**
     * Exception thrown when JSON parsing fails.
     */
    public static class JsonParseException extends Exception {
        private final int position;

        public JsonParseException(String message, int position) {
            super(message + " at position " + position);
            this.position = position;
        }

        public int getPosition() {
            return position;
        }
    }

    // ========== Core API ==========

    /**
     * Parse a JSON string into a Java object.
     * @param json JSON string to parse
     * @return Parsed object (Map, List, String, Long, Double, Boolean, or null)
     * @throws JsonParseException if the JSON is invalid
     */
    public static Object parse(String json) throws JsonParseException {
        return parse(json, null);
    }

    /**
     * Parses like {@link #parse(String)}, and records where each value of every object and
     * array starts: {@code positions} maps a parsed Map or List (by identity) to a table from
     * its keys (or indexes) to the character offset of the value. Package-private: this is
     * what lets a shape point a defect at the field's own line.
     */
    static Object parse(String json, java.util.IdentityHashMap<Object, Map<Object, Integer>> positions)
            throws JsonParseException {
        if (json == null) {
            throw new JsonParseException("JSON string is null", 0);
        }
        JsonParser parser = new JsonParser(json);
        parser.positions = positions;
        Object result = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isEOF()) {
            throw new JsonParseException("Unexpected characters after JSON value", parser.position);
        }
        return result;
    }

    /**
     * Parse a JSON string, returning null on error instead of throwing.
     * @param json JSON string to parse
     * @return Parsed object, or null if parsing fails
     */
    public static Object parseOrNull(String json) {
        try {
            return parse(json);
        } catch (JsonParseException e) {
            return null;
        }
    }

    /**
     * Convert a Java object to JSON string.
     * @param obj Object to serialize (Map, List or any other Collection, a Java array,
     *            a record, String, Number, Boolean, or null). Any Iterable (a range included) or array is
     *            written as a JSON array, in its iteration order.
     * @return JSON string
     */
    public static String stringify(Object obj) {
        return stringifyInternal(obj, 0, false);
    }

    /**
     * Convert a Java object to pretty-printed JSON string.
     * @param obj Object to serialize
     * @return Pretty-printed JSON string with indentation
     */
    public static String stringifyPretty(Object obj) {
        return stringifyInternal(obj, 0, true);
    }

    // ========== Type-safe accessors ==========

    /**
     * Cast object to Map (JSON object).
     * @param obj Object to cast
     * @return Map if obj is a Map, null otherwise
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> asObject(Object obj) {
        return (obj instanceof Map) ? (Map<String, Object>) obj : null;
    }

    /**
     * Cast object to List (JSON array).
     * @param obj Object to cast
     * @return List if obj is a List, null otherwise
     */
    @SuppressWarnings("unchecked")
    public static List<Object> asArray(Object obj) {
        return (obj instanceof List) ? (List<Object>) obj : null;
    }

    /**
     * Get a value from a JSON object by key.
     * @param obj JSON object (Map)
     * @param key Key to look up
     * @return Value associated with key, or null
     */
    public static Object get(Object obj, String key) {
        Map<String, Object> map = asObject(obj);
        return (map != null) ? map.get(key) : null;
    }

    /**
     * Get a String value from a JSON object by key.
     * @param obj JSON object
     * @param key Key to look up
     * @return String value, or null if not found or not a String
     */
    public static String getString(Object obj, String key) {
        Object value = get(obj, key);
        return (value instanceof String) ? (String) value : null;
    }

    /**
     * Get an Integer value from a JSON object by key.
     * @param obj JSON object
     * @param key Key to look up
     * @return Integer value, or null if not found, not a number, or not a whole number within Int range
     */
    public static Integer getInt(Object obj, String key) {
        Object value = get(obj, key);
        if (value instanceof Number) {
            Long v = Scalars.integral((Number) value, Integer.MIN_VALUE, Integer.MAX_VALUE);
            return v == null ? null : Integer.valueOf(v.intValue());
        }
        return null;
    }

    /**
     * Get a Double value from a JSON object by key.
     * @param obj JSON object
     * @param key Key to look up
     * @return Double value, or null if not found or not a number
     */
    public static Double getDouble(Object obj, String key) {
        Object value = get(obj, key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return null;
    }

    /**
     * Get a Boolean value from a JSON object by key.
     * @param obj JSON object
     * @param key Key to look up
     * @return Boolean value, or null if not found or not a Boolean
     */
    public static Boolean getBoolean(Object obj, String key) {
        Object value = get(obj, key);
        return (value instanceof Boolean) ? (Boolean) value : null;
    }

    /**
     * Get a Long value from a JSON object by key.
     * @return Long value, or null if not found, not a number, or not a whole number within Long range
     */
    public static Long getLong(Object obj, String key) {
        Object value = get(obj, key);
        return (value instanceof Number) ? Scalars.integral((Number) value, Long.MIN_VALUE, Long.MAX_VALUE) : null;
    }

    /**
     * Get a Float value from a JSON object by key.
     * @return Float value, or null if not found or not a number
     */
    public static Float getFloat(Object obj, String key) {
        Object value = get(obj, key);
        return (value instanceof Number) ? ((Number) value).floatValue() : null;
    }

    /**
     * Get a Short value from a JSON object by key.
     * @return Short value, or null if not found, not a number, or not a whole number within Short range
     */
    public static Short getShort(Object obj, String key) {
        Object value = get(obj, key);
        if (!(value instanceof Number)) return null;
        Long v = Scalars.integral((Number) value, Short.MIN_VALUE, Short.MAX_VALUE);
        return v == null ? null : Short.valueOf(v.shortValue());
    }

    /**
     * Get a Byte value from a JSON object by key.
     * @return Byte value, or null if not found, not a number, or not a whole number within Byte range
     */
    public static Byte getByte(Object obj, String key) {
        Object value = get(obj, key);
        if (!(value instanceof Number)) return null;
        Long v = Scalars.integral((Number) value, Byte.MIN_VALUE, Byte.MAX_VALUE);
        return v == null ? null : Byte.valueOf(v.byteValue());
    }

    // ========== Defaulted accessors (missing/wrong-typed key -> default) ==========
    // The plain getInt/getDouble/... return a boxed value that is null when the key
    // is absent or has the wrong type; assigning that to a non-null primitive throws
    // NullPointerException. These *Or variants return a primitive with an explicit
    // fallback, so a missing key is handled without a null dereference.

    public static String getStringOr(Object obj, String key, String defaultValue) {
        String v = getString(obj, key);
        return v != null ? v : defaultValue;
    }
    public static int getIntOr(Object obj, String key, int defaultValue) {
        Integer v = getInt(obj, key);
        return v != null ? v : defaultValue;
    }
    public static long getLongOr(Object obj, String key, long defaultValue) {
        Long v = getLong(obj, key);
        return v != null ? v : defaultValue;
    }
    public static double getDoubleOr(Object obj, String key, double defaultValue) {
        Double v = getDouble(obj, key);
        return v != null ? v : defaultValue;
    }
    public static float getFloatOr(Object obj, String key, float defaultValue) {
        Float v = getFloat(obj, key);
        return v != null ? v : defaultValue;
    }
    public static boolean getBooleanOr(Object obj, String key, boolean defaultValue) {
        Boolean v = getBoolean(obj, key);
        return v != null ? v : defaultValue;
    }

    // ========== Builder helpers ==========

    /**
     * Create a new empty JSON object (LinkedHashMap).
     * @return Empty map
     */
    public static Map<String, Object> object() {
        return new LinkedHashMap<>();
    }

    /**
     * Create a new empty JSON array (ArrayList).
     * @return Empty list
     */
    public static List<Object> array() {
        return new ArrayList<>();
    }

    // ========== JSON Parser (recursive descent) ==========

    private static class JsonParser {
        private final String json;
        private int position = 0;
        java.util.IdentityHashMap<Object, Map<Object, Integer>> positions;

        JsonParser(String json) {
            this.json = json;
        }

        boolean isEOF() {
            return position >= json.length();
        }

        char peek() throws JsonParseException {
            if (isEOF()) {
                throw new JsonParseException("Unexpected end of JSON", position);
            }
            return json.charAt(position);
        }

        char consume() throws JsonParseException {
            char c = peek();
            position++;
            return c;
        }

        void skipWhitespace() {
            while (!isEOF()) {
                char c = json.charAt(position);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                    position++;
                } else {
                    break;
                }
            }
        }

        private Map<Object, Integer> track(Object container) {
            if (positions == null) return null;
            Map<Object, Integer> at = new HashMap<>();
            positions.put(container, at);
            return at;
        }

        private static final int MAX_DEPTH = 512;
        private int depth = 0;

        private void enter() throws JsonParseException {
            if (++depth > MAX_DEPTH) {
                throw new JsonParseException("Nesting too deep (limit " + MAX_DEPTH + ")", position);
            }
        }

        Object parseValue() throws JsonParseException {
            skipWhitespace();
            if (isEOF()) {
                throw new JsonParseException("Unexpected end of JSON", position);
            }

            char c = peek();
            switch (c) {
                case '{':
                    enter();
                    try { return parseObject(); } finally { depth--; }
                case '[':
                    enter();
                    try { return parseArray(); } finally { depth--; }
                case '"':
                    return parseString();
                case 't':
                    return parseTrue();
                case 'f':
                    return parseFalse();
                case 'n':
                    return parseNull();
                case '-':
                case '0': case '1': case '2': case '3': case '4':
                case '5': case '6': case '7': case '8': case '9':
                    return parseNumber();
                default:
                    throw new JsonParseException("Unexpected character: " + c, position);
            }
        }

        Map<String, Object> parseObject() throws JsonParseException {
            Map<String, Object> result = new LinkedHashMap<>();
            Map<Object, Integer> at = track(result);
            consume(); // consume '{'
            skipWhitespace();

            // Empty object
            if (!isEOF() && peek() == '}') {
                consume();
                return result;
            }

            while (true) {
                skipWhitespace();

                // Parse key (must be string)
                if (peek() != '"') {
                    throw new JsonParseException("Expected string key", position);
                }
                String key = parseString();

                skipWhitespace();

                // Expect ':'
                if (peek() != ':') {
                    throw new JsonParseException("Expected ':' after object key", position);
                }
                consume();

                skipWhitespace();

                // Parse value
                if (at != null) at.put(key, position);
                Object value = parseValue();
                result.put(key, value);

                skipWhitespace();

                char c = peek();
                if (c == '}') {
                    consume();
                    break;
                } else if (c == ',') {
                    consume();
                } else {
                    throw new JsonParseException("Expected ',' or '}' in object", position);
                }
            }

            return result;
        }

        List<Object> parseArray() throws JsonParseException {
            List<Object> result = new ArrayList<>();
            Map<Object, Integer> at = track(result);
            consume(); // consume '['
            skipWhitespace();

            // Empty array
            if (!isEOF() && peek() == ']') {
                consume();
                return result;
            }

            while (true) {
                skipWhitespace();
                if (at != null) at.put(result.size(), position);
                Object value = parseValue();
                result.add(value);

                skipWhitespace();

                char c = peek();
                if (c == ']') {
                    consume();
                    break;
                } else if (c == ',') {
                    consume();
                } else {
                    throw new JsonParseException("Expected ',' or ']' in array", position);
                }
            }

            return result;
        }

        String parseString() throws JsonParseException {
            consume(); // consume opening '"'
            StringBuilder sb = new StringBuilder();

            while (true) {
                if (isEOF()) {
                    throw new JsonParseException("Unterminated string", position);
                }

                char c = consume();

                if (c == '"') {
                    break; // End of string
                } else if (c == '\\') {
                    // Escape sequence
                    if (isEOF()) {
                        throw new JsonParseException("Unterminated string escape", position);
                    }
                    char escape = consume();
                    switch (escape) {
                        case '"':  sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/':  sb.append('/'); break;
                        case 'b':  sb.append('\b'); break;
                        case 'f':  sb.append('\f'); break;
                        case 'n':  sb.append('\n'); break;
                        case 'r':  sb.append('\r'); break;
                        case 't':  sb.append('\t'); break;
                        case 'u':
                            // Unicode escape: u+4 hex digits
                            if (position + 4 > json.length()) {
                                throw new JsonParseException("Invalid unicode escape", position);
                            }
                            String hex = json.substring(position, position + 4);
                            try {
                                int codePoint = Integer.parseInt(hex, 16);
                                sb.append((char) codePoint);
                                position += 4;
                            } catch (NumberFormatException e) {
                                throw new JsonParseException("Invalid unicode escape", position);
                            }
                            break;
                        default:
                            throw new JsonParseException("Invalid escape sequence: \\" + escape, position);
                    }
                } else if (c < 0x20) {
                    // Control characters must be escaped
                    throw new JsonParseException("Unescaped control character", position);
                } else {
                    sb.append(c);
                }
            }

            return sb.toString();
        }

        Object parseNumber() throws JsonParseException {
            int start = position;

            // Optional minus sign
            if (peek() == '-') {
                consume();
            }

            if (isEOF()) {
                throw new JsonParseException("Invalid number", position);
            }

            // Integer part
            if (peek() == '0') {
                consume();
            } else if (peek() >= '1' && peek() <= '9') {
                while (!isEOF() && peek() >= '0' && peek() <= '9') {
                    consume();
                }
            } else {
                throw new JsonParseException("Invalid number", position);
            }

            boolean isFloat = false;

            // Fractional part
            if (!isEOF() && peek() == '.') {
                isFloat = true;
                consume();
                if (isEOF() || peek() < '0' || peek() > '9') {
                    throw new JsonParseException("Invalid number: expected digit after '.'", position);
                }
                while (!isEOF() && peek() >= '0' && peek() <= '9') {
                    consume();
                }
            }

            // Exponent part
            if (!isEOF() && (peek() == 'e' || peek() == 'E')) {
                isFloat = true;
                consume();
                if (!isEOF() && (peek() == '+' || peek() == '-')) {
                    consume();
                }
                if (isEOF() || peek() < '0' || peek() > '9') {
                    throw new JsonParseException("Invalid number: expected digit in exponent", position);
                }
                while (!isEOF() && peek() >= '0' && peek() <= '9') {
                    consume();
                }
            }

            String numStr = json.substring(start, position);
            try {
                if (isFloat) {
                    double d = Double.parseDouble(numStr);
                    // JSON has no Infinity: a magnitude beyond Double would otherwise be
                    // read as Infinity and written back as null (#3323).
                    if (Double.isInfinite(d)) {
                        throw new JsonParseException("Number out of range: " + numStr, start);
                    }
                    return d;
                } else if (numStr.length() < 19 || (numStr.startsWith("-") && numStr.length() < 20)) {
                    return Long.parseLong(numStr);
                } else {
                    // An integer beyond Long (a 64-bit unsigned id) keeps its value (#3323).
                    java.math.BigInteger b = new java.math.BigInteger(numStr);
                    return b.bitLength() <= 63 ? (Object) b.longValue() : b;
                }
            } catch (NumberFormatException e) {
                throw new JsonParseException("Invalid number format", start);
            }
        }

        Boolean parseTrue() throws JsonParseException {
            if (json.startsWith("true", position)) {
                position += 4;
                return Boolean.TRUE;
            }
            throw new JsonParseException("Invalid literal", position);
        }

        Boolean parseFalse() throws JsonParseException {
            if (json.startsWith("false", position)) {
                position += 5;
                return Boolean.FALSE;
            }
            throw new JsonParseException("Invalid literal", position);
        }

        Object parseNull() throws JsonParseException {
            if (json.startsWith("null", position)) {
                position += 4;
                return null;
            }
            throw new JsonParseException("Invalid literal", position);
        }
    }

    // ========== JSON Stringifier ==========

    private static String stringifyInternal(Object obj, int depth, boolean pretty) {
        if (obj == null) {
            return "null";
        } else if (obj instanceof String) {
            return stringifyString((String) obj);
        } else if (obj instanceof Boolean) {
            return obj.toString();
        } else if (obj instanceof Number) {
            // JSON (RFC 8259) has no token for a non-finite number -- Json::parse can
            // never produce NaN or +/-Infinity, so neither should stringify emit one.
            // JSON.stringify's well-known JS convention (write `null`) keeps the result
            // parseable instead of producing a bare word no conformant parser accepts.
            if (obj instanceof Double d && (d.isNaN() || d.isInfinite())) {
                return "null";
            }
            if (obj instanceof Float f && (f.isNaN() || f.isInfinite())) {
                return "null";
            }
            return obj.toString();
        } else if (obj instanceof Map) {
            return stringifyObject((Map<?, ?>) obj, depth, pretty);
        } else if (obj instanceof Collection) {
            // A List keeps its order; a Set or other Collection is written in its own
            // iteration order. Before #2993 a Set fell through to the toString() fallback.
            return stringifyArray((Collection<?>) obj, depth, pretty);
        } else if (obj instanceof Iterable && !(obj instanceof java.nio.file.Path)) {
            // An Iterable that is not a Collection, such as a range `1..3` (#3010).
            // A Path is Iterable<Path> but is a single value, so it keeps the string form.
            List<Object> items = new ArrayList<>();
            for (Object item : (Iterable<?>) obj) {
                items.add(item);
            }
            return stringifyArray(items, depth, pretty);
        } else if (obj.getClass().isArray()) {
            // Object and primitive arrays alike; the fallback below wrote the JVM
            // identity string ("[I@2d1dee39"), which changes on every run (#2993).
            int n = java.lang.reflect.Array.getLength(obj);
            List<Object> items = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                items.add(java.lang.reflect.Array.get(obj, i));
            }
            return stringifyArray(items, depth, pretty);
        } else if (obj.getClass().getAnnotation(OnionRecordMarker.class) != null) {
            return stringifyObject(recordToMap(obj), depth, pretty);
        } else {
            // Fallback for unknown types - convert to string
            return stringifyString(obj.toString());
        }
    }

    /**
     * Reads an Onion record's components, in declaration order, into a Map suitable for
     * {@link #stringifyObject}. An Onion record is not a {@code java.lang.Record} (it is a
     * plain class with private final fields and public accessor methods), so the compiler-
     * applied {@link OnionRecordMarker} annotation is the only reliable source of both the
     * component names and their declaration order; each name has a matching public no-arg
     * accessor method.
     */
    private static Map<String, Object> recordToMap(Object rec) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String name : rec.getClass().getAnnotation(OnionRecordMarker.class).value()) {
            try {
                map.put(name, rec.getClass().getMethod(name).invoke(rec));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(
                    "onion.Json: record component accessor " + name + "() is missing or inaccessible", e);
            }
        }
        return map;
    }

    private static String stringifyObject(Map<?, ?> map, int depth, boolean pretty) {
        if (map.isEmpty()) {
            return "{}";
        }

        StringBuilder sb = new StringBuilder();
        sb.append('{');

        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;

            if (pretty) {
                sb.append('\n');
                sb.append(indent(depth + 1));
            }

            String key = entry.getKey().toString();
            sb.append(stringifyString(key));
            sb.append(':');
            if (pretty) {
                sb.append(' ');
            }
            sb.append(stringifyInternal(entry.getValue(), depth + 1, pretty));
        }

        if (pretty) {
            sb.append('\n');
            sb.append(indent(depth));
        }
        sb.append('}');

        return sb.toString();
    }

    private static String stringifyArray(Collection<?> list, int depth, boolean pretty) {
        if (list.isEmpty()) {
            return "[]";
        }

        StringBuilder sb = new StringBuilder();
        sb.append('[');

        boolean first = true;
        for (Object item : list) {
            if (!first) {
                sb.append(',');
            }
            first = false;

            if (pretty) {
                sb.append('\n');
                sb.append(indent(depth + 1));
            }

            sb.append(stringifyInternal(item, depth + 1, pretty));
        }

        if (pretty) {
            sb.append('\n');
            sb.append(indent(depth));
        }
        sb.append(']');

        return sb.toString();
    }

    private static String stringifyString(String str) {
        StringBuilder sb = new StringBuilder();
        sb.append('"');

        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        // Control characters - use unicode escape
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }

        sb.append('"');
        return sb.toString();
    }

    private static String indent(int depth) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < depth * 2; i++) {
            sb.append(' ');
        }
        return sb.toString();
    }

    // ========== Navigable JSON values ==========

    /**
     * Parses JSON into a navigable value supporting indexing:
     *   val v = Json::value(text)
     *   v["user"]["name"].asString()
     *   v["tags"][0].asString()
     */
    public static Value value(String json) throws JsonParseException {
        return new Value(parse(json));
    }

    public static final class Value {
        private final Object raw;

        public Value(Object raw) { this.raw = raw; }

        /** Object member access; returns a null-holding Value when absent. */
        public Value get(String key) {
            if (raw instanceof java.util.Map<?, ?> m) return new Value(m.get(key));
            return new Value(null);
        }

        /** Array element access; returns a null-holding Value when out of range. */
        public Value get(int index) {
            if (raw instanceof java.util.List<?> l && index >= 0 && index < l.size()) {
                return new Value(l.get(index));
            }
            return new Value(null);
        }

        public boolean isNull() { return raw == null; }

        public int size() {
            if (raw instanceof java.util.List<?> l) return l.size();
            if (raw instanceof java.util.Map<?, ?> m) return m.size();
            return 0;
        }

        public String asString() { return raw == null ? null : String.valueOf(raw); }

        /** The number as an Int; 0 when absent, not a number, a fraction, or outside Int range (as {@link #getInt}, never a wrapped value). */
        public int asInt() {
            if (!(raw instanceof Number n)) return 0;
            Long v = Scalars.integral(n, Integer.MIN_VALUE, Integer.MAX_VALUE);
            return v == null ? 0 : v.intValue();
        }

        /** The number as a Long; 0 when absent, not a number, a fraction, or outside Long range. */
        public long asLong() {
            if (!(raw instanceof Number n)) return 0L;
            Long v = Scalars.integral(n, Long.MIN_VALUE, Long.MAX_VALUE);
            return v == null ? 0L : v;
        }

        public double asDouble() { return raw instanceof Number n ? n.doubleValue() : 0.0; }

        public boolean asBoolean() { return Boolean.TRUE.equals(raw); }

        /** The underlying Map/List/String/Number/Boolean/null. */
        public Object raw() { return raw; }

        @Override
        public String toString() { return stringify(raw); }
    }
}
