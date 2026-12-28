import net.rim.device.api.ui.UiApplication;

/**
 * Entry point for MeteoWeather (莓天气), a BlackBerry 9900 weather app
 * powered by Open-Meteo.
 */
public final class MeteoWeather extends UiApplication {
    public static void main(String[] args) {
        MeteoWeather app = new MeteoWeather();
        app.enterEventDispatcher();
    }

    public MeteoWeather() {
        pushScreen(new WeatherScreen());
    }
}
