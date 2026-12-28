import javax.microedition.rms.RecordStore;

final class WeatherStore {
    private static final String STORE_NAME = "MeteoWeather";
    private static final int RECORD_SETTINGS = 1;
    private static final int RECORD_CACHE_JSON = 2;
    private static final int RECORD_CACHE_TIME = 3;
    private static final int RECORD_CACHE_LOCATION = 4;

    private WeatherStore() {
    }

    static Settings loadSettings() {
        Settings defaults = Settings.defaults();
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(STORE_NAME, true);
            if (store.getNumRecords() < RECORD_SETTINGS) {
                return defaults;
            }
            byte[] data = store.getRecord(RECORD_SETTINGS);
            if (data == null || data.length == 0) {
                return defaults;
            }
            String text = new String(data, "UTF-8");
            String name = field(text, "name");
            if (name == null || name.length() == 0) {
                name = defaults.location.name;
            }
            String admin1 = field(text, "admin1");
            if (admin1 == null) {
                admin1 = "";
            }
            String country = field(text, "country");
            if (country == null) {
                country = "";
            }
            double latitude = parseDouble(field(text, "lat"), defaults.location.latitude);
            double longitude = parseDouble(field(text, "lon"), defaults.location.longitude);
            if (latitude < -90.0 || latitude > 90.0 || longitude < -180.0 || longitude > 180.0) {
                return defaults;
            }
            int units = parseInt(field(text, "units"), Settings.UNITS_METRIC);
            if (units != Settings.UNITS_IMPERIAL) {
                units = Settings.UNITS_METRIC;
            }
            int language = parseInt(field(text, "lang"), Settings.LANG_ZH);
            if (language != Settings.LANG_EN) {
                language = Settings.LANG_ZH;
            }
            return new Settings(new Location(name, admin1, country, latitude, longitude),
                    units, language);
        } catch (Exception e) {
            return defaults;
        } finally {
            close(store);
        }
    }

    static boolean saveSettings(Settings settings) {
        if (settings == null || settings.location == null) {
            return false;
        }
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(STORE_NAME, true);
            StringBuffer text = new StringBuffer();
            text.append("units=").append(settings.units).append('\n');
            text.append("lang=").append(settings.language).append('\n');
            text.append("lat=").append(Location.formatCoordinate(settings.location.latitude)).append('\n');
            text.append("lon=").append(Location.formatCoordinate(settings.location.longitude)).append('\n');
            text.append("name=").append(sanitize(settings.location.name)).append('\n');
            text.append("admin1=").append(sanitize(settings.location.admin1)).append('\n');
            text.append("country=").append(sanitize(settings.location.country)).append('\n');
            putRecord(store, RECORD_SETTINGS, text.toString());
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            close(store);
        }
    }

    static boolean saveCache(String json, long fetchedAt, Location location) {
        if (json == null || json.length() == 0 || location == null) {
            return false;
        }
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(STORE_NAME, true);
            putRecord(store, RECORD_CACHE_JSON, json);
            putRecord(store, RECORD_CACHE_TIME, Long.toString(fetchedAt));
            putRecord(store, RECORD_CACHE_LOCATION, locationKey(location));
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            close(store);
        }
    }

    static WeatherData loadCachedWeather(Location expectedLocation) {
        if (expectedLocation == null) {
            return null;
        }
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(STORE_NAME, true);
            if (store.getNumRecords() < RECORD_CACHE_LOCATION) {
                return null;
            }
            byte[] locationData = store.getRecord(RECORD_CACHE_LOCATION);
            if (locationData == null || locationData.length == 0) {
                return null;
            }
            String cachedKey = new String(locationData, "UTF-8");
            if (!locationKey(expectedLocation).equals(cachedKey)) {
                return null;
            }
            byte[] data = store.getRecord(RECORD_CACHE_JSON);
            if (data == null || data.length == 0) {
                return null;
            }
            String json = new String(data, "UTF-8");
            long fetchedAt = 0L;
            byte[] timeData = store.getRecord(RECORD_CACHE_TIME);
            if (timeData != null && timeData.length > 0) {
                try {
                    fetchedAt = Long.parseLong(new String(timeData, "UTF-8").trim());
                } catch (Exception ignored) {
                    fetchedAt = 0L;
                }
            }
            return WeatherData.parseForecast(json, fetchedAt);
        } catch (Exception e) {
            return null;
        } finally {
            close(store);
        }
    }

    private static String locationKey(Location location) {
        return Location.formatCoordinate(location.latitude) + ","
                + Location.formatCoordinate(location.longitude);
    }

    static void clearCache() {
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(STORE_NAME, true);
            int count = store.getNumRecords();
            if (count >= RECORD_CACHE_JSON) {
                putRecord(store, RECORD_CACHE_JSON, "");
            }
            if (count >= RECORD_CACHE_TIME) {
                putRecord(store, RECORD_CACHE_TIME, "0");
            }
            if (count >= RECORD_CACHE_LOCATION) {
                putRecord(store, RECORD_CACHE_LOCATION, "");
            }
        } catch (Exception ignored) {
        } finally {
            close(store);
        }
    }

    private static void putRecord(RecordStore store, int id, String text) throws Exception {
        byte[] data = text.getBytes("UTF-8");
        if (store.getNumRecords() >= id) {
            store.setRecord(id, data, 0, data.length);
        } else {
            store.addRecord(data, 0, data.length);
        }
    }

    private static String field(String text, String key) {
        int start = 0;
        int length = text.length();
        while (start < length) {
            int end = text.indexOf('\n', start);
            if (end < 0) {
                end = length;
            }
            String line = text.substring(start, end);
            if (line.length() > 0 && line.charAt(line.length() - 1) == '\r') {
                line = line.substring(0, line.length() - 1);
            }
            String prefix = key + "=";
            if (line.startsWith(prefix)) {
                return line.substring(prefix.length());
            }
            start = end + 1;
        }
        return null;
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('\n', ' ').replace('\r', ' ');
    }

    private static double parseDouble(String value, double fallback) {
        if (value == null || value.length() == 0) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.length() == 0) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static void close(RecordStore store) {
        if (store != null) {
            try {
                store.closeRecordStore();
            } catch (Exception ignored) {
            }
        }
    }
}
