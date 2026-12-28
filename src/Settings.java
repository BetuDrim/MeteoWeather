final class Settings {
    static final int UNITS_METRIC = 0;
    static final int UNITS_IMPERIAL = 1;
    static final int LANG_ZH = 0;
    static final int LANG_EN = 1;

    Location location;
    int units;
    int language;

    Settings(Location location, int units, int language) {
        this.location = location != null ? location : Location.defaultLocation();
        this.units = units == UNITS_IMPERIAL ? UNITS_IMPERIAL : UNITS_METRIC;
        this.language = language == LANG_EN ? LANG_EN : LANG_ZH;
    }

    static Settings defaults() {
        return new Settings(Location.defaultLocation(), UNITS_METRIC, LANG_ZH);
    }

    boolean isImperial() {
        return units == UNITS_IMPERIAL;
    }

    boolean isEnglish() {
        return language == LANG_EN;
    }
}
