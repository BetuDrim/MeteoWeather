import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Vector;

import javax.microedition.io.Connection;
import javax.microedition.io.Connector;
import javax.microedition.io.HttpConnection;

import net.rim.device.api.system.DeviceInfo;
import net.rim.device.api.system.WLANInfo;

final class WeatherClient {
    private static final String FORECAST_URL = "http://api.open-meteo.com/v1/forecast";
    private static final String GEOCODE_URL = "http://geocoding-api.open-meteo.com/v1/search";
    private static final int MAX_RESPONSE_BYTES = 262144;

    private static final String[] ROUTE_LABELS = {
        "直连", "MDS", "Wi-Fi", "BIS-B", "默认"
    };
    private static final String[] ROUTE_LABELS_EN = {
        "Direct", "MDS", "Wi-Fi", "BIS-B", "Default"
    };
    private static final String[] ROUTE_SUFFIXES = {
        ";deviceside=true",
        ";deviceside=false",
        ";interface=wifi",
        ";deviceside=false;ConnectionType=mds-public",
        ""
    };
    private static final int[] SIMULATOR_ROUTES = { 0, 1, 2, 4, 3 };
    private static final int[] WIFI_ROUTES = { 2, 0, 1, 3, 4 };
    private static final int[] DEVICE_ROUTES = { 0, 1, 3, 4 };

    private static final char[] HEX = {
        '0', '1', '2', '3', '4', '5', '6', '7',
        '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'
    };

    private WeatherClient() {
    }

    static Vector searchCities(String query) throws WeatherException {
        String trimmed = query != null ? query.trim() : "";
        if (trimmed.length() == 0) {
            throw new WeatherException(Strings.t("请输入城市名", "Enter a city name"));
        }
        StringBuffer url = new StringBuffer(GEOCODE_URL);
        url.append("?name=").append(urlEncode(trimmed));
        url.append("&count=6&language=");
        url.append(Strings.isEnglish() ? "en" : "zh");
        url.append("&format=json");
        String body = httpGet(url.toString());
        return WeatherData.parseGeocode(body);
    }

    static String fetchForecastJson(Location location) throws WeatherException {
        if (location == null) {
            throw new WeatherException(Strings.t("尚未选择城市", "No city selected"));
        }
        StringBuffer url = new StringBuffer(FORECAST_URL);
        url.append("?latitude=").append(Location.formatCoordinate(location.latitude));
        url.append("&longitude=").append(Location.formatCoordinate(location.longitude));
        url.append("&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,");
        url.append("precipitation,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m");
        url.append("&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,");
        url.append("precipitation_probability_max,wind_speed_10m_max,uv_index_max");
        url.append("&timezone=auto&forecast_days=7");
        return httpGet(url.toString());
    }

    private static String httpGet(String url) throws WeatherException {
        int[] routes = routeOrder();
        StringBuffer failures = new StringBuffer();
        for (int i = 0; i < routes.length; i++) {
            int route = routes[i];
            HttpConnection connection = null;
            InputStream input = null;
            try {
                Connection raw = Connector.open(
                        url + ROUTE_SUFFIXES[route], Connector.READ, true);
                if (!(raw instanceof HttpConnection)) {
                    try {
                        raw.close();
                    } catch (Exception ignored) {
                    }
                    throw new java.io.IOException(Strings.t(
                            "返回连接类型不受支持", "Unsupported connection type"));
                }
                connection = (HttpConnection) raw;
                connection.setRequestMethod(HttpConnection.GET);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty(
                        "User-Agent", "MeteoWeather/1.0 (BlackBerry 9900; BBOS 7.1)");
                connection.setRequestProperty("Connection", "close");

                int status = connection.getResponseCode();
                if (status != HttpConnection.HTTP_OK) {
                    String message = connection.getResponseMessage();
                    StringBuffer error = new StringBuffer();
                    error.append(Strings.t("Open-Meteo 返回 HTTP ",
                            "Open-Meteo returned HTTP ")).append(status);
                    if (message != null && message.length() > 0) {
                        error.append(' ').append(message);
                    }
                    throw new WeatherException(error.toString());
                }

                input = connection.openInputStream();
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int total = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_RESPONSE_BYTES) {
                        throw new WeatherException(Strings.t(
                                "Open-Meteo 响应数据过大",
                                "Open-Meteo response is too large"));
                    }
                    output.write(buffer, 0, read);
                }
                return new String(output.toByteArray(), "UTF-8");
            } catch (WeatherException e) {
                throw e;
            } catch (Exception e) {
                appendFailure(failures, route, e);
            } finally {
                if (input != null) {
                    try {
                        input.close();
                    } catch (Exception ignored) {
                    }
                }
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        throw new WeatherException(Strings.t("无法连接 Open-Meteo（",
                "Unable to reach Open-Meteo (") + failures.toString()
                + Strings.t("）", ")"));
    }

    private static int[] routeOrder() {
        if (DeviceInfo.isSimulator()) {
            return SIMULATOR_ROUTES;
        }
        if (WLANInfo.getWLANState() == WLANInfo.WLAN_STATE_CONNECTED) {
            return WIFI_ROUTES;
        }
        return DEVICE_ROUTES;
    }

    private static void appendFailure(StringBuffer failures, int route,
            Exception error) {
        if (failures.length() > 220) {
            return;
        }
        if (failures.length() > 0) {
            failures.append("; ");
        }
        failures.append(Strings.t(ROUTE_LABELS[route], ROUTE_LABELS_EN[route]))
                .append(':');
        if (error != null) {
            String message = error.getMessage();
            if (message == null || message.length() == 0) {
                message = error.getClass().getName();
            }
            if (message.length() > 54) {
                message = message.substring(0, 54) + "...";
            }
            failures.append(message);
        } else {
            failures.append(Strings.t("连接失败", "connection failed"));
        }
    }

    private static String urlEncode(String value) {
        try {
            byte[] bytes = value.getBytes("UTF-8");
            StringBuffer encoded = new StringBuffer(bytes.length * 3);
            for (int i = 0; i < bytes.length; i++) {
                int b = bytes[i] & 0xFF;
                if ((b >= 'A' && b <= 'Z') || (b >= 'a' && b <= 'z')
                        || (b >= '0' && b <= '9')
                        || b == '-' || b == '_' || b == '.' || b == '~') {
                    encoded.append((char) b);
                } else {
                    encoded.append('%');
                    encoded.append(HEX[(b >> 4) & 0x0F]);
                    encoded.append(HEX[b & 0x0F]);
                }
            }
            return encoded.toString();
        } catch (Exception e) {
            return value;
        }
    }
}
