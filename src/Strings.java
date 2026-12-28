/**
 * In-app Chinese/English text selector. Language is loaded from RMS settings
 * at startup and changed from the main menu.
 */
final class Strings {
    private static boolean _english;

    private Strings() {
    }

    static void setLanguage(int language) {
        _english = language == Settings.LANG_EN;
    }

    static boolean isEnglish() {
        return _english;
    }

    static String t(String zh, String en) {
        return _english ? en : zh;
    }
}
