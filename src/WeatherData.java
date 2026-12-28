import java.util.Hashtable;
import java.util.Vector;

final class WeatherData {
    String currentTime = "";
    String timezone = "";
    double temperatureC;
    double apparentC;
    int humidity;
    int weatherCode;
    int isDay;
    double precipitationMm;
    double windSpeedKmh;
    int windDirectionDeg;
    double windGustKmh;
    int cloudCover;
    long fetchedAt;

    int dayCount;
    String[] dates = new String[0];
    int[] dayCodes = new int[0];
    double[] dayMaxC = new double[0];
    double[] dayMinC = new double[0];
    String[] sunrises = new String[0];
    String[] sunsets = new String[0];
    int[] precipProb = new int[0];
    double[] windMaxKmh = new double[0];
    double[] uvMax = new double[0];

    String conditionText() {
        return conditionText(weatherCode);
    }

    double todayMaxC() {
        return dayCount > 0 ? dayMaxC[0] : temperatureC;
    }

    double todayMinC() {
        return dayCount > 0 ? dayMinC[0] : temperatureC;
    }

    int todayPrecipProb() {
        return dayCount > 0 ? precipProb[0] : 0;
    }

    String sunriseToday() {
        return timePart(sunrises, 0);
    }

    String sunsetToday() {
        return timePart(sunsets, 0);
    }

    static WeatherData parseForecast(String json, long fetchedAt) throws WeatherException {
        Object parsed = JsonParser.parse(json);
        Hashtable root = JsonParser.asObject(parsed);
        if (root == null) {
            throw new WeatherException(Strings.t("天气数据格式无效", "Invalid weather data format"));
        }
        if (Boolean.TRUE.equals(root.get("error"))) {
            throw new WeatherException("Open-Meteo: "
                    + JsonParser.getString(root, "reason",
                            Strings.t("请求失败", "request failed")));
        }

        Hashtable current = JsonParser.asObject(root.get("current"));
        if (current == null) {
            throw new WeatherException(Strings.t("天气数据缺少 current 字段",
                    "Weather data is missing current fields"));
        }

        WeatherData data = new WeatherData();
        data.fetchedAt = fetchedAt > 0 ? fetchedAt : System.currentTimeMillis();
        data.timezone = JsonParser.getString(root, "timezone", "");
        data.currentTime = JsonParser.getString(current, "time", "");
        data.temperatureC = JsonParser.getDouble(current, "temperature_2m", 0);
        data.apparentC = JsonParser.getDouble(current, "apparent_temperature", data.temperatureC);
        data.humidity = clampPercent(JsonParser.getInt(current, "relative_humidity_2m", 0));
        data.weatherCode = JsonParser.getInt(current, "weather_code", 0);
        data.isDay = JsonParser.getInt(current, "is_day", 1);
        data.precipitationMm = Math.max(0.0, JsonParser.getDouble(current, "precipitation", 0));
        data.windSpeedKmh = Math.max(0.0, JsonParser.getDouble(current, "wind_speed_10m", 0));
        data.windDirectionDeg = normalizeDegrees(JsonParser.getInt(current, "wind_direction_10m", 0));
        data.windGustKmh = Math.max(data.windSpeedKmh,
                JsonParser.getDouble(current, "wind_gusts_10m", data.windSpeedKmh));
        data.cloudCover = clampPercent(JsonParser.getInt(current, "cloud_cover", 0));

        Hashtable daily = JsonParser.asObject(root.get("daily"));
        if (daily != null) {
            parseDaily(data, daily);
        }
        return data;
    }

    private static void parseDaily(WeatherData data, Hashtable daily) {
        Vector time = JsonParser.asArray(daily.get("time"));
        if (time == null) {
            return;
        }
        int count = time.size();
        if (count > 7) {
            count = 7;
        }
        if (count <= 0) {
            return;
        }

        Vector codes = JsonParser.asArray(daily.get("weather_code"));
        Vector maxTemps = JsonParser.asArray(daily.get("temperature_2m_max"));
        Vector minTemps = JsonParser.asArray(daily.get("temperature_2m_min"));
        Vector sunrise = JsonParser.asArray(daily.get("sunrise"));
        Vector sunset = JsonParser.asArray(daily.get("sunset"));
        Vector probability = JsonParser.asArray(daily.get("precipitation_probability_max"));
        Vector windMax = JsonParser.asArray(daily.get("wind_speed_10m_max"));
        Vector uv = JsonParser.asArray(daily.get("uv_index_max"));

        data.dayCount = count;
        data.dates = new String[count];
        data.dayCodes = new int[count];
        data.dayMaxC = new double[count];
        data.dayMinC = new double[count];
        data.sunrises = new String[count];
        data.sunsets = new String[count];
        data.precipProb = new int[count];
        data.windMaxKmh = new double[count];
        data.uvMax = new double[count];

        for (int i = 0; i < count; i++) {
            data.dates[i] = JsonParser.stringAt(time, i, "");
            data.dayCodes[i] = JsonParser.intAt(codes, i, 0);
            data.dayMaxC[i] = JsonParser.doubleAt(maxTemps, i, data.temperatureC);
            data.dayMinC[i] = JsonParser.doubleAt(minTemps, i, data.temperatureC);
            data.sunrises[i] = JsonParser.stringAt(sunrise, i, "");
            data.sunsets[i] = JsonParser.stringAt(sunset, i, "");
            data.precipProb[i] = clampPercent(JsonParser.intAt(probability, i, 0));
            data.windMaxKmh[i] = Math.max(0.0, JsonParser.doubleAt(windMax, i, 0));
            data.uvMax[i] = Math.max(0.0, JsonParser.doubleAt(uv, i, 0));
        }
    }

    static Vector parseGeocode(String json) throws WeatherException {
        Object parsed = JsonParser.parse(json);
        Hashtable root = JsonParser.asObject(parsed);
        if (root == null) {
            throw new WeatherException(Strings.t("城市搜索返回格式无效",
                    "Invalid city search response"));
        }
        if (Boolean.TRUE.equals(root.get("error"))) {
            throw new WeatherException("Open-Meteo: "
                    + JsonParser.getString(root, "reason",
                            Strings.t("城市搜索失败", "city search failed")));
        }

        Vector locations = new Vector();
        Vector results = JsonParser.asArray(root.get("results"));
        if (results == null) {
            return locations;
        }
        for (int i = 0; i < results.size(); i++) {
            Hashtable item = JsonParser.asObject(results.elementAt(i));
            if (item == null) {
                continue;
            }
            String name = JsonParser.getString(item, "name", "").trim();
            if (name.length() == 0) {
                continue;
            }
            Object latValue = item.get("latitude");
            Object lonValue = item.get("longitude");
            if (!(latValue instanceof Double) || !(lonValue instanceof Double)) {
                continue;
            }
            double lat = ((Double) latValue).doubleValue();
            double lon = ((Double) lonValue).doubleValue();
            if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0) {
                continue;
            }
            String admin1 = JsonParser.getString(item, "admin1", "");
            String country = JsonParser.getString(item, "country", "");
            locations.addElement(new Location(name, admin1, country, lat, lon));
            if (locations.size() >= 8) {
                break;
            }
        }
        return locations;
    }

    static String conditionText(int code) {
        switch (code) {
            case 0:
                return Strings.t("晴", "Clear");
            case 1:
                return Strings.t("晴间多云", "Mainly clear");
            case 2:
                return Strings.t("多云", "Partly cloudy");
            case 3:
                return Strings.t("阴", "Overcast");
            case 45:
                return Strings.t("雾", "Fog");
            case 48:
                return Strings.t("雾凇", "Rime fog");
            case 51:
                return Strings.t("小毛毛雨", "Light drizzle");
            case 53:
                return Strings.t("中毛毛雨", "Moderate drizzle");
            case 55:
                return Strings.t("大毛毛雨", "Dense drizzle");
            case 56:
                return Strings.t("冻毛毛雨", "Light freezing drizzle");
            case 57:
                return Strings.t("强冻毛毛雨", "Dense freezing drizzle");
            case 61:
                return Strings.t("小雨", "Light rain");
            case 63:
                return Strings.t("中雨", "Moderate rain");
            case 65:
                return Strings.t("大雨", "Heavy rain");
            case 66:
                return Strings.t("冻雨", "Light freezing rain");
            case 67:
                return Strings.t("强冻雨", "Heavy freezing rain");
            case 71:
                return Strings.t("小雪", "Light snow");
            case 73:
                return Strings.t("中雪", "Moderate snow");
            case 75:
                return Strings.t("大雪", "Heavy snow");
            case 77:
                return Strings.t("米雪", "Snow grains");
            case 80:
                return Strings.t("阵雨", "Light rain showers");
            case 81:
                return Strings.t("强阵雨", "Moderate rain showers");
            case 82:
                return Strings.t("暴雨", "Violent rain showers");
            case 85:
                return Strings.t("阵雪", "Light snow showers");
            case 86:
                return Strings.t("强阵雪", "Heavy snow showers");
            case 95:
                return Strings.t("雷阵雨", "Thunderstorm");
            case 96:
                return Strings.t("雷阵雨伴冰雹", "Thunderstorm with hail");
            case 97:
                return Strings.t("强雷阵雨", "Heavy thunderstorm");
            case 99:
                return Strings.t("强雷暴伴冰雹", "Thunderstorm with heavy hail");
            default:
                return Strings.t("多云", "Partly cloudy");
        }
    }

    static String windDirectionText(int degrees) {
        int index = (int) Math.floor((normalizeDegrees(degrees) + 22.5) / 45.0) % 8;
        switch (index) {
            case 0:
                return Strings.t("北", "N");
            case 1:
                return Strings.t("东北", "NE");
            case 2:
                return Strings.t("东", "E");
            case 3:
                return Strings.t("东南", "SE");
            case 4:
                return Strings.t("南", "S");
            case 5:
                return Strings.t("西南", "SW");
            case 6:
                return Strings.t("西", "W");
            case 7:
                return Strings.t("西北", "NW");
            default:
                return Strings.t("北", "N");
        }
    }

    private String timePart(String[] values, int index) {
        if (values == null || index < 0 || index >= values.length) {
            return "--:--";
        }
        String raw = values[index];
        if (raw == null) {
            return "--:--";
        }
        int marker = raw.indexOf('T');
        if (marker < 0 || marker + 6 > raw.length()) {
            return raw.length() > 0 ? raw : "--:--";
        }
        return raw.substring(marker + 1, marker + 6);
    }

    private static int clampPercent(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 100) {
            return 100;
        }
        return value;
    }

    private static int normalizeDegrees(int degrees) {
        int value = degrees % 360;
        return value < 0 ? value + 360 : value;
    }
}
