import java.util.Hashtable;
import java.util.Vector;

/**
 * Small JSON reader for the subset returned by Open-Meteo.
 * Java 1.3 compatible: no generics and no enhanced for loops.
 */
final class JsonParser {
    static final Object NULL = new Object();

    private final String _text;
    private int _pos;

    private JsonParser(String text) {
        _text = text;
        _pos = 0;
    }

    static Object parse(String text) throws WeatherException {
        if (text == null) {
            throw new WeatherException(Strings.t("响应内容为空", "Empty response"));
        }
        JsonParser parser = new JsonParser(text);
        parser.skipWhitespace();
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (parser._pos != text.length()) {
            throw parser.error(Strings.t("JSON 末尾存在多余字符",
                    "Unexpected trailing characters in JSON"));
        }
        return value;
    }

    static Hashtable asObject(Object value) {
        return value instanceof Hashtable ? (Hashtable) value : null;
    }

    static Vector asArray(Object value) {
        return value instanceof Vector ? (Vector) value : null;
    }

    static String getString(Hashtable object, String key, String fallback) {
        if (object == null) {
            return fallback;
        }
        Object value = object.get(key);
        return value instanceof String ? (String) value : fallback;
    }

    static double getDouble(Hashtable object, String key, double fallback) {
        if (object == null) {
            return fallback;
        }
        Object value = object.get(key);
        if (value instanceof Double) {
            return ((Double) value).doubleValue();
        }
        return fallback;
    }

    static int getInt(Hashtable object, String key, int fallback) {
        return roundInt(getDouble(object, key, fallback));
    }

    static String stringAt(Vector array, int index, String fallback) {
        if (array == null || index < 0 || index >= array.size()) {
            return fallback;
        }
        Object value = array.elementAt(index);
        return value instanceof String ? (String) value : fallback;
    }

    static double doubleAt(Vector array, int index, double fallback) {
        if (array == null || index < 0 || index >= array.size()) {
            return fallback;
        }
        Object value = array.elementAt(index);
        if (value instanceof Double) {
            return ((Double) value).doubleValue();
        }
        return fallback;
    }

    static int intAt(Vector array, int index, int fallback) {
        return roundInt(doubleAt(array, index, fallback));
    }

    private static int roundInt(double value) {
        return (int) (value >= 0.0 ? value + 0.5 : value - 0.5);
    }

    private Object readValue() throws WeatherException {
        skipWhitespace();
        if (_pos >= _text.length()) {
            throw error(Strings.t("JSON 意外结束", "Unexpected end of JSON"));
        }
        char c = _text.charAt(_pos);
        if (c == '{') {
            return readObject();
        }
        if (c == '[') {
            return readArray();
        }
        if (c == '"') {
            return readString();
        }
        if (c == 't') {
            expect("true");
            return Boolean.TRUE;
        }
        if (c == 'f') {
            expect("false");
            return Boolean.FALSE;
        }
        if (c == 'n') {
            expect("null");
            return NULL;
        }
        if (c == '-' || (c >= '0' && c <= '9')) {
            return readNumber();
        }
        throw error(Strings.t("无法识别的 JSON 字符 '",
                "Unrecognized JSON character '") + c + "'");
    }

    private Hashtable readObject() throws WeatherException {
        _pos++;
        Hashtable result = new Hashtable();
        skipWhitespace();
        if (peek('}')) {
            _pos++;
            return result;
        }
        while (true) {
            skipWhitespace();
            if (!peek('"')) {
                throw error(Strings.t("对象键必须是字符串",
                        "Object key must be a string"));
            }
            String key = readString();
            skipWhitespace();
            if (!peek(':')) {
                throw error(Strings.t("缺少冒号", "Missing colon"));
            }
            _pos++;
            Object value = readValue();
            result.put(key, value == null ? NULL : value);
            skipWhitespace();
            if (peek('}')) {
                _pos++;
                return result;
            }
            if (!peek(',')) {
                throw error(Strings.t("对象缺少逗号或右花括号",
                        "Object is missing a comma or closing brace"));
            }
            _pos++;
        }
    }

    private Vector readArray() throws WeatherException {
        _pos++;
        Vector result = new Vector();
        skipWhitespace();
        if (peek(']')) {
            _pos++;
            return result;
        }
        while (true) {
            Object value = readValue();
            result.addElement(value == null ? NULL : value);
            skipWhitespace();
            if (peek(']')) {
                _pos++;
                return result;
            }
            if (!peek(',')) {
                throw error(Strings.t("数组缺少逗号或右方括号",
                        "Array is missing a comma or closing bracket"));
            }
            _pos++;
        }
    }

    private String readString() throws WeatherException {
        _pos++;
        StringBuffer buffer = new StringBuffer();
        while (_pos < _text.length()) {
            char c = _text.charAt(_pos++);
            if (c == '"') {
                return buffer.toString();
            }
            if (c == '\\') {
                if (_pos >= _text.length()) {
                    throw error(Strings.t("字符串转义不完整",
                            "Incomplete string escape"));
                }
                char escaped = _text.charAt(_pos++);
                switch (escaped) {
                    case '"':
                        buffer.append('"');
                        break;
                    case '\\':
                        buffer.append('\\');
                        break;
                    case '/':
                        buffer.append('/');
                        break;
                    case 'b':
                        buffer.append('\b');
                        break;
                    case 'f':
                        buffer.append('\f');
                        break;
                    case 'n':
                        buffer.append('\n');
                        break;
                    case 'r':
                        buffer.append('\r');
                        break;
                    case 't':
                        buffer.append('\t');
                        break;
                    case 'u':
                        if (_pos + 4 > _text.length()) {
                            throw error(Strings.t("Unicode 转义不完整",
                                    "Incomplete Unicode escape"));
                        }
                        String hex = _text.substring(_pos, _pos + 4);
                        try {
                            buffer.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException e) {
                            throw error(Strings.t("无效的 Unicode 转义",
                                    "Invalid Unicode escape"));
                        }
                        _pos += 4;
                        break;
                    default:
                        throw error(Strings.t("不支持的转义字符",
                                "Unsupported escape character"));
                }
            } else if (c < 0x20) {
                throw error(Strings.t("字符串中包含未转义的控制字符",
                        "Unescaped control character in string"));
            } else {
                buffer.append(c);
            }
        }
        throw error(Strings.t("字符串未闭合", "Unterminated string"));
    }

    private Object readNumber() throws WeatherException {
        int start = _pos;
        if (_text.charAt(_pos) == '-') {
            _pos++;
        }
        while (_pos < _text.length() && isDigit(_text.charAt(_pos))) {
            _pos++;
        }
        if (_pos < _text.length() && _text.charAt(_pos) == '.') {
            _pos++;
            while (_pos < _text.length() && isDigit(_text.charAt(_pos))) {
                _pos++;
            }
        }
        if (_pos < _text.length()) {
            char exp = _text.charAt(_pos);
            if (exp == 'e' || exp == 'E') {
                _pos++;
                if (_pos < _text.length()) {
                    char sign = _text.charAt(_pos);
                    if (sign == '+' || sign == '-') {
                        _pos++;
                    }
                }
                while (_pos < _text.length() && isDigit(_text.charAt(_pos))) {
                    _pos++;
                }
            }
        }
        if (_pos == start) {
            throw error(Strings.t("无效数字", "Invalid number"));
        }
        try {
            return Double.valueOf(_text.substring(start, _pos));
        } catch (NumberFormatException e) {
            throw error(Strings.t("无效数字", "Invalid number"));
        }
    }

    private void expect(String word) throws WeatherException {
        if (!_text.startsWith(word, _pos)) {
            throw error(Strings.t("无效字面量", "Invalid literal"));
        }
        _pos += word.length();
    }

    private void skipWhitespace() {
        while (_pos < _text.length()) {
            char c = _text.charAt(_pos);
            if (c == ' ' || c == '\n' || c == '\r' || c == '\t') {
                _pos++;
            } else {
                break;
            }
        }
    }

    private boolean peek(char expected) {
        return _pos < _text.length() && _text.charAt(_pos) == expected;
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private WeatherException error(String message) {
        return new WeatherException(message
                + Strings.t("（位置 ", " (at position ") + _pos
                + Strings.t("）", ")"));
    }
}
