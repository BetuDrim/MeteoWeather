import java.util.Timer;
import java.util.TimerTask;

import net.rim.device.api.ui.MenuItem;
import net.rim.device.api.ui.Screen;
import net.rim.device.api.ui.UiApplication;
import net.rim.device.api.ui.component.Dialog;
import net.rim.device.api.ui.component.Menu;
import net.rim.device.api.ui.container.FullScreen;

/**
 * Full-screen host for the weather dashboard. Handles background loading,
 * cached data, unit switching and navigation to the city search screen.
 */
final class WeatherScreen extends FullScreen {
    private final WeatherField _field;
    private final Timer _timer;
    private Settings _settings;
    private WeatherData _weather;
    private int _generation;
    private boolean _loading;

    WeatherScreen() {
        super(Screen.DEFAULT_MENU | Screen.NO_SYSTEM_MENU_ITEMS);

        _settings = WeatherStore.loadSettings();
        if (_settings == null) {
            _settings = Settings.defaults();
        }
        Strings.setLanguage(_settings.language);

        _field = new WeatherField(this);
        _field.setSettings(_settings);
        add(_field);

        _weather = WeatherStore.loadCachedWeather(_settings.location);
        if (_weather != null) {
            _field.setWeather(_weather);
        }

        _timer = new Timer();
        _timer.schedule(new TimerTask() {
            public void run() {
                _field.tick();
            }
        }, 0L, 120L);

        _field.setFocus();
        refresh();
    }

    void refresh() {
        if (_loading) {
            return;
        }
        startFetch(_settings.location);
    }

    void selectLocation(Location location) {
        if (location == null) {
            return;
        }
        _settings.location = location;
        WeatherStore.saveSettings(_settings);

        _weather = null;
        _field.setWeather(null);
        _field.setSettings(_settings);
        _field.setError(null);

        startFetch(location);
    }

    private void startFetch(final Location location) {
        final int generation = ++_generation;
        _loading = true;
        _field.setLoading(true);
        _field.setError(null);

        Thread worker = new Thread(new Runnable() {
            public void run() {
                WeatherData data = null;
                String errorMessage = null;
                long fetchedAt = System.currentTimeMillis();
                try {
                    String json = WeatherClient.fetchForecastJson(location);
                    data = WeatherData.parseForecast(json, fetchedAt);
                    WeatherStore.saveCache(json, fetchedAt, location);
                } catch (WeatherException e) {
                    errorMessage = e.getMessage();
                } catch (Exception e) {
                    String detail = e.getMessage();
                    errorMessage = Strings.t("无法解析天气数据", "Unable to parse weather data")
                            + (detail != null && detail.length() > 0
                                    ? Strings.t("：", ": ") + detail : "");
                }

                final WeatherData result = data;
                final String failure = errorMessage;
                runOnUi(new Runnable() {
                    public void run() {
                        if (generation != _generation) {
                            return;
                        }
                        _loading = false;
                        _field.setLoading(false);
                        if (result != null) {
                            _weather = result;
                            _field.setWeather(result);
                            _field.setError(null);
                        } else {
                            _field.setError(failure != null && failure.length() > 0
                                    ? failure
                                    : Strings.t("无法获取天气数据",
                                            "Unable to fetch weather data"));
                        }
                    }
                });
            }
        }, "MeteoWeather-Fetch");
        worker.setPriority(Thread.NORM_PRIORITY - 1);
        worker.start();
    }

    private void runOnUi(Runnable runnable) {
        UiApplication app = UiApplication.getUiApplication();
        if (app != null) {
            app.invokeLater(runnable);
        }
    }

    private void toggleUnits() {
        _settings.units = _settings.isImperial()
                ? Settings.UNITS_METRIC : Settings.UNITS_IMPERIAL;
        WeatherStore.saveSettings(_settings);
        _field.setSettings(_settings);
    }

    private void toggleLanguage() {
        _settings.language = _settings.isEnglish()
                ? Settings.LANG_ZH : Settings.LANG_EN;
        Strings.setLanguage(_settings.language);
        if (_settings.location != null) {
            _settings.location = _settings.location.localized(_settings.isEnglish());
        }
        WeatherStore.saveSettings(_settings);
        _field.setSettings(_settings);
    }

    private void openSearch() {
        UiApplication.getUiApplication().pushScreen(new SearchScreen(this));
    }

    private void showAbout() {
        if (Strings.isEnglish()) {
            Dialog.inform("MeteoWeather 1.0.0\n\n"
                    + "Open-Meteo live weather and 7-day forecast\n"
                    + "Default city: Beijing · Tap an error or Menu to refresh\n\n"
                    + "Weather data from Open-Meteo.com\n"
                    + "https://open-meteo.com/");
        } else {
            Dialog.inform("莓天气 1.0.0\n\n"
                    + "Open-Meteo 实时天气与未来 7 天预报\n"
                    + "默认城市：北京 · 点击错误提示或菜单可刷新\n\n"
                    + "天气数据来自 Open-Meteo.com\n"
                    + "https://open-meteo.com/");
        }
    }

    protected void makeMenu(Menu menu, int instance) {
        menu.add(new MenuItem(Strings.t("刷新天气", "Refresh Weather"), 0x100000, 0) {
            public void run() {
                refresh();
            }
        });
        menu.add(new MenuItem(Strings.t("更换城市", "Change City"), 0x200000, 0) {
            public void run() {
                openSearch();
            }
        });
        menu.add(new MenuItem(_settings.isImperial()
                ? Strings.t("切换为摄氏度 (°C)", "Switch to Celsius (°C)")
                : Strings.t("切换为华氏度 (°F)", "Switch to Fahrenheit (°F)"),
                0x300000, 0) {
            public void run() {
                toggleUnits();
            }
        });
        menu.add(new MenuItem(Strings.t("语言：English", "Language: 中文"),
                0x400000, 0) {
            public void run() {
                toggleLanguage();
            }
        });
        menu.add(new MenuItem(Strings.t("关于莓天气", "About MeteoWeather"),
                0x500000, 0) {
            public void run() {
                showAbout();
            }
        });
        menu.add(new MenuItem(Strings.t("退出", "Exit"), 0x600000, 0) {
            public void run() {
                System.exit(0);
            }
        });
    }

    public boolean onClose() {
        _generation++;
        _timer.cancel();
        return super.onClose();
    }
}
