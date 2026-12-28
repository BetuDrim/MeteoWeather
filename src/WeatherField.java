import java.util.Calendar;
import java.util.Date;

import net.rim.device.api.system.Display;
import net.rim.device.api.ui.DrawStyle;
import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.Font;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.TouchEvent;
import net.rim.device.api.ui.UiApplication;

/**
 * Full-screen, custom-painted weather dashboard sized for the 640x480
 * BlackBerry 9900 display.
 */
final class WeatherField extends Field {
    private static final int TEXT_LEFT = DrawStyle.LEFT | DrawStyle.VCENTER;
    private static final int WHITE = 0xFFFFFF;
    private static final int TEXT_SOFT = 0xD6E6F5;
    private static final int TEXT_MUTED = 0xAEC8DF;

    private final WeatherScreen _screen;

    private final Font _fontEyebrow;
    private final Font _fontCity;
    private final Font _fontSubtitle;
    private final Font _fontTemp;
    private final Font _fontTempSmall;
    private final Font _fontCondition;
    private final Font _fontSection;
    private final Font _fontBody;
    private final Font _fontBodyBold;
    private final Font _fontSmall;
    private final Font _fontSmallBold;
    private final Font _fontTiny;
    private final Font _fontTinyBold;
    private final Font _fontValue;
    private final Font _fontDay;
    private final Font _fontHigh;
    private final Font _fontLow;
    private final Font _fontRain;
    private final Font _fontPill;
    private final Font _fontErrorTitle;

    private int _w;
    private int _h;
    private Settings _settings;
    private Location _location;
    private WeatherData _weather;
    private boolean _loading;
    private String _error;

    private int _bgTop;
    private int _bgBottom;
    private int _accent;
    private boolean _night;

    WeatherField(WeatherScreen screen) {
        super(Field.USE_ALL_WIDTH | Field.FOCUSABLE);
        _screen = screen;
        _settings = Settings.defaults();
        _location = _settings.location;

        Font base = Font.getDefault();
        _fontEyebrow = base.derive(Font.BOLD, 14);
        _fontCity = base.derive(Font.BOLD, 32);
        _fontSubtitle = base.derive(Font.PLAIN, 15);
        _fontTemp = base.derive(Font.BOLD, 100);
        _fontTempSmall = base.derive(Font.BOLD, 82);
        _fontCondition = base.derive(Font.BOLD, 30);
        _fontSection = base.derive(Font.BOLD, 22);
        _fontBody = base.derive(Font.PLAIN, 17);
        _fontBodyBold = base.derive(Font.BOLD, 17);
        _fontSmall = base.derive(Font.PLAIN, 15);
        _fontSmallBold = base.derive(Font.BOLD, 15);
        _fontTiny = base.derive(Font.PLAIN, 14);
        _fontTinyBold = base.derive(Font.BOLD, 14);
        _fontValue = base.derive(Font.BOLD, 18);
        _fontDay = base.derive(Font.BOLD, 18);
        _fontHigh = base.derive(Font.BOLD, 21);
        _fontLow = base.derive(Font.PLAIN, 18);
        _fontRain = base.derive(Font.PLAIN, 14);
        _fontPill = base.derive(Font.BOLD, 14);
        _fontErrorTitle = base.derive(Font.BOLD, 30);

        int width = Display.getWidth();
        int height = Display.getHeight();
        _w = width > 0 ? width : 640;
        _h = height > 0 ? height : 480;
    }

    void setSettings(Settings settings) {
        if (settings != null) {
            _settings = settings;
            _location = settings.location;
        }
        invalidate();
    }

    void setWeather(WeatherData weather) {
        _weather = weather;
        invalidate();
    }

    void setLoading(boolean loading) {
        _loading = loading;
        invalidate();
    }

    void setError(String error) {
        _error = error;
        invalidate();
    }

    void tick() {
        if (!_loading) {
            return;
        }
        UiApplication app = UiApplication.getUiApplication();
        if (app != null) {
            app.invokeLater(new Runnable() {
                public void run() {
                    if (_loading) {
                        invalidate();
                    }
                }
            });
        }
    }

    protected void layout(int width, int height) {
        if (width > 0 && height > 0) {
            _w = width;
            _h = height;
        }
        setExtent(_w, _h);
    }

    public int getPreferredWidth() {
        return _w;
    }

    public int getPreferredHeight() {
        return _h;
    }

    protected boolean navigationClick(int status, int time) {
        if (_error != null && !_loading) {
            _screen.refresh();
            return true;
        }
        return false;
    }

    protected boolean touchEvent(TouchEvent message) {
        if (message.getEvent() == TouchEvent.CLICK && _error != null && !_loading) {
            _screen.refresh();
            return true;
        }
        return false;
    }

    protected void paint(Graphics g) {
        applyTheme();
        drawBackground(g);
        drawHeader(g);
        if (_weather != null) {
            drawHero(g);
            drawDetails(g);
            drawDaily(g);
        } else if (_error != null && !_loading) {
            drawErrorCard(g);
        } else {
            drawLoadingCard(g);
        }
        drawFooter(g);
        g.setGlobalAlpha(255);
    }

    // ------------------------------------------------------------------
    // Theme and background
    // ------------------------------------------------------------------

    private void applyTheme() {
        _night = false;
        if (_weather == null) {
            if (_error != null) {
                _bgTop = 0x182238;
                _bgBottom = 0x3B4E6B;
                _accent = 0x93C5FD;
            } else {
                _bgTop = 0x0A2748;
                _bgBottom = 0x1D6E9F;
                _accent = 0x7DD3FC;
            }
            return;
        }

        int code = _weather.weatherCode;
        boolean night = _weather.isDay == 0;
        _night = night;

        if (code == 0 || code == 1) {
            if (night) {
                _bgTop = 0x070D24;
                _bgBottom = 0x1C2A68;
                _accent = 0xFDE68A;
            } else {
                _bgTop = 0x0A3A66;
                _bgBottom = 0x1E7FBF;
                _accent = 0xFDE68A;
            }
        } else if (code == 2 || code == 3) {
            if (night) {
                _bgTop = 0x0A1226;
                _bgBottom = 0x2A3A5C;
                _accent = 0xBFDBFE;
            } else {
                _bgTop = 0x1C3B57;
                _bgBottom = 0x507A99;
                _accent = 0xBAE6FD;
            }
        } else if (code == 45 || code == 48) {
            _bgTop = 0x2A3A4A;
            _bgBottom = 0x5A6E82;
            _accent = 0xE2EEF8;
        } else if (code == 71 || code == 73 || code == 75 || code == 77
                || code == 85 || code == 86) {
            if (night) {
                _bgTop = 0x0B1A33;
                _bgBottom = 0x2C4A6E;
                _accent = 0xE0F2FE;
            } else {
                _bgTop = 0x1A3D5F;
                _bgBottom = 0x4E83AE;
                _accent = 0xE0F2FE;
            }
        } else if (code == 95 || code == 96 || code == 97 || code == 99) {
            if (night) {
                _bgTop = 0x0E0A20;
                _bgBottom = 0x2A214E;
                _accent = 0xFDE047;
            } else {
                _bgTop = 0x1B1433;
                _bgBottom = 0x40336A;
                _accent = 0xFDE047;
            }
        } else {
            if (night) {
                _bgTop = 0x091426;
                _bgBottom = 0x1D3B5A;
                _accent = 0x7DD3FC;
            } else {
                _bgTop = 0x0F2440;
                _bgBottom = 0x2B5D80;
                _accent = 0x7DD3FC;
            }
        }
    }

    private void drawBackground(Graphics g) {
        int bands = 40;
        for (int i = 0; i < bands; i++) {
            int y0 = (_h * i) / bands;
            int y1 = (_h * (i + 1)) / bands;
            g.setColor(mixColor(_bgTop, _bgBottom, (float) i / (float) (bands - 1)));
            g.fillRect(0, y0, _w, y1 - y0 + 1);
        }

        g.setGlobalAlpha(15);
        g.setColor(WHITE);
        fillCircleI(g, _w - 78, 64, 132, WHITE);
        g.setGlobalAlpha(8);
        fillCircleI(g, 34, _h - 40, 150, WHITE);

        if (_night) {
            for (int i = 0; i < 26; i++) {
                int sx = 18 + ((i * 137 + 43) % (_w - 36));
                int sy = 8 + ((i * 83 + 19) % 210);
                int size = (i % 6 == 0) ? 3 : 2;
                g.setGlobalAlpha(60 + (i % 4) * 35);
                g.setColor(WHITE);
                g.fillRect(sx, sy, size, size);
            }
        }
        g.setGlobalAlpha(255);
    }

    private int mixColor(int from, int to, float t) {
        int fr = (from >> 16) & 0xFF;
        int fg = (from >> 8) & 0xFF;
        int fb = from & 0xFF;
        int tr = (to >> 16) & 0xFF;
        int tg = (to >> 8) & 0xFF;
        int tb = to & 0xFF;
        int r = (int) (fr + (tr - fr) * t);
        int gg = (int) (fg + (tg - fg) * t);
        int b = (int) (fb + (tb - fb) * t);
        return (r << 16) | (gg << 8) | b;
    }

    // ------------------------------------------------------------------
    // Header
    // ------------------------------------------------------------------

    private void drawHeader(Graphics g) {
        drawLeft(g, Strings.t("莓天气  ·  OPEN-METEO",
                "METEO WEATHER  ·  OPEN-METEO"), 20, 13, _fontEyebrow, _accent);

        String statusText;
        int statusColor;
        if (_loading) {
            statusText = Strings.t("更新中", "Updating");
            statusColor = _accent;
        } else if (_error != null) {
            if (_weather != null) {
                statusText = Strings.t("离线缓存", "Cached");
                statusColor = 0xFBBF24;
            } else {
                statusText = Strings.t("加载失败", "Failed");
                statusColor = 0xF87171;
            }
        } else {
            statusText = Strings.t("已更新", "Updated");
            statusColor = 0x34D399;
        }

        int statusW = _fontPill.getAdvance(statusText) + 36;
        int statusX = _w - 16 - statusW;
        int unitW = 48;
        int unitX = statusX - 8 - unitW;

        String city = _location != null && _location.name.length() > 0
                ? _location.name : Strings.t("未选择城市", "No city");
        city = fitText(_fontCity, city, Math.max(40, unitX - 14 - 20));
        drawShadowLeft(g, city, 20, 46, _fontCity, WHITE, 1, 2);
        int cityEnd = 20 + _fontCity.getAdvance(city);

        String sub = _location != null ? _location.subtitle() : "";
        int subX = cityEnd + 10;
        int subMax = unitX - 12 - subX;
        if (subMax > 36) {
            sub = fitText(_fontSubtitle, sub, subMax);
            drawLeft(g, sub, subX, 51, _fontSubtitle, 0xCFE2F4);
        }

        drawPill(g, unitX, 22, unitW, 28,
                0xFFFFFF, 28, 0xFFFFFF, 82,
                _settings.isImperial() ? "°F" : "°C", WHITE);
        drawStatusPill(g, statusX, 22, statusW, 28, statusColor, statusText);
        g.setGlobalAlpha(255);
    }

    private void drawPill(Graphics g, int x, int y, int w, int h,
            int fillColor, int fillAlpha, int borderColor, int borderAlpha,
            String text, int textColor) {
        g.setGlobalAlpha(fillAlpha);
        g.setColor(fillColor);
        g.fillRoundRect(x, y, w, h, h / 2, h / 2);
        g.setGlobalAlpha(borderAlpha);
        g.setColor(borderColor);
        g.drawRoundRect(x, y, w, h, h / 2, h / 2);
        g.setGlobalAlpha(255);
        int tx = x + (w - _fontPill.getAdvance(text)) / 2;
        drawLeft(g, text, tx, y + h / 2, _fontPill, textColor);
    }

    private void drawStatusPill(Graphics g, int x, int y, int w, int h,
            int color, String text) {
        g.setGlobalAlpha(52);
        g.setColor(color);
        g.fillRoundRect(x, y, w, h, h / 2, h / 2);
        g.setGlobalAlpha(155);
        g.setColor(color);
        g.drawRoundRect(x, y, w, h, h / 2, h / 2);
        g.setGlobalAlpha(255);
        fillCircleI(g, x + 13, y + h / 2, 3, color);
        drawLeft(g, text, x + 20, y + h / 2, _fontPill, WHITE);
    }

    // ------------------------------------------------------------------
    // Current weather hero
    // ------------------------------------------------------------------

    private void drawHero(Graphics g) {
        String tempText = temp(_weather.temperatureC);
        Font tempFont = _fontTemp;
        if (tempFont.getAdvance(tempText) > 200) {
            tempFont = _fontTempSmall;
        }
        drawShadowLeft(g, tempText, 22, 121, tempFont, WHITE, 2, 3);
        drawWeatherIcon(g, _weather.weatherCode, _weather.isDay, 294, 116, 108);
        String condition = fitText(_fontCondition, _weather.conditionText(), 336);
        drawShadowLeft(g, condition, 24, 193, _fontCondition, WHITE, 1, 2);

        String sub;
        if (Strings.isEnglish()) {
            sub = "Feels " + temp(_weather.apparentC)
                    + " · " + temp(_weather.todayMinC())
                    + "~" + temp(_weather.todayMaxC())
                    + " · Rain " + _weather.todayPrecipProb() + "%";
        } else {
            sub = "体感 " + temp(_weather.apparentC)
                    + "  ·  今日 " + temp(_weather.todayMinC())
                    + " ~ " + temp(_weather.todayMaxC())
                    + "  ·  降水 " + _weather.todayPrecipProb() + "%";
        }
        sub = fitText(_fontBody, sub, 340);
        drawLeft(g, sub, 24, 222, _fontBody, TEXT_SOFT);
    }

    private void drawDetails(Graphics g) {
        int x = 368;
        int y = 58;
        int w = 256;
        int h = 182;
        drawCard(g, x, y, w, h, 18);

        g.setGlobalAlpha(25);
        g.setColor(WHITE);
        for (int r = 1; r < 4; r++) {
            g.fillRect(x + 12, y + 8 + r * 42 - 2, w - 24, 1);
        }
        g.fillRect(x + 128, y + 14, 1, h - 28);
        g.setGlobalAlpha(255);

        int col0 = x + 14;
        int col1 = x + 134;
        int maxW = 110;

        drawDetailCell(g, col0, y + 8, maxW,
                Strings.t("体感温度", "Feels"), temp(_weather.apparentC));
        drawDetailCell(g, col1, y + 8, maxW,
                Strings.t("相对湿度", "Humidity"), _weather.humidity + "%");

        String wind = WeatherData.windDirectionText(_weather.windDirectionDeg)
                + " " + formatWind(_weather.windSpeedKmh) + " " + windUnit();
        drawDetailCell(g, col0, y + 50, maxW, Strings.t("风向风速", "Wind"), wind);
        drawDetailCell(g, col1, y + 50, maxW, Strings.t("降水量", "Precip"),
                formatDecimal(_settings.isImperial()
                        ? _weather.precipitationMm * 0.0393701
                        : _weather.precipitationMm) + " " + precipUnit());

        drawDetailCell(g, col0, y + 92, maxW, Strings.t("云量", "Cloud"),
                _weather.cloudCover + "%");
        drawDetailCell(g, col1, y + 92, maxW, Strings.t("阵风", "Gust"),
                formatWind(_weather.windGustKmh) + " " + windUnit());

        drawDetailCell(g, col0, y + 134, maxW, Strings.t("日出", "Sunrise"),
                _weather.sunriseToday());
        drawDetailCell(g, col1, y + 134, maxW, Strings.t("日落", "Sunset"),
                _weather.sunsetToday());
    }

    private void drawDetailCell(Graphics g, int x, int rowTop, int maxWidth,
            String label, String value) {
        drawLeft(g, label, x, rowTop + 8, _fontTiny, TEXT_MUTED);
        drawLeft(g, fitText(_fontValue, value, maxWidth), x, rowTop + 28, _fontValue, WHITE);
    }

    // ------------------------------------------------------------------
    // Seven day forecast
    // ------------------------------------------------------------------

    private void drawDaily(Graphics g) {
        int x = 16;
        int y = _h - 234;
        int w = _w - 32;
        int h = 188;
        drawCard(g, x, y, w, h, 18);

        drawLeft(g, Strings.t("未来 7 天", "7-Day Forecast"),
                x + 16, y + 19, _fontSection, WHITE);
        drawRight(g, Strings.t("最高 / 最低 · 降水概率", "High / Low · Rain"),
                x + w - 16, y + 20, _fontTiny, TEXT_MUTED);

        int count = _weather.dayCount;
        if (count <= 0) {
            drawCenter(g, Strings.t("暂无每日预报数据", "No daily forecast data"),
                    x + w / 2, y + h / 2, _fontBody, TEXT_SOFT);
            return;
        }
        if (count > 7) {
            count = 7;
        }

        int innerX = x + 10;
        int innerW = w - 20;
        int colW = innerW / count;

        g.setGlobalAlpha(26);
        g.setColor(_accent);
        g.fillRoundRect(innerX + 3, y + 34, colW - 6, 145, 12, 12);
        g.setGlobalAlpha(24);
        g.setColor(WHITE);
        for (int i = 1; i < count; i++) {
            g.fillRect(innerX + colW * i, y + 42, 1, 128);
        }
        g.setGlobalAlpha(255);

        for (int i = 0; i < count; i++) {
            int cx = innerX + colW * i + colW / 2;
            String label = dayLabel(i, _weather.dates[i]);
            int labelColor = i == 0 ? _accent : WHITE;
            Font dayFont = (i == 1 && Strings.isEnglish()) ? _fontSmallBold : _fontDay;
            label = fitText(dayFont, label, colW - 6);
            drawCenter(g, label, cx, y + 48, dayFont, labelColor);

            drawWeatherIcon(g, _weather.dayCodes[i], 1, cx, y + 82, 34);
            drawCenter(g, temp(_weather.dayMaxC[i]), cx, y + 111, _fontHigh, WHITE);
            drawCenter(g, temp(_weather.dayMinC[i]), cx, y + 134, _fontLow, 0xCFE2F3);

            int probability = _weather.precipProb[i];
            int rainColor = probability > 0 ? 0x9FE3FF : 0x9DB7CF;
            String rainText = Strings.isEnglish()
                    ? "Rain " + probability + "%"
                    : "降水 " + probability + "%";
            drawCenter(g, rainText, cx, y + 158, _fontRain, rainColor);
        }
    }

    private String dayLabel(int index, String date) {
        if (index == 0) {
            return Strings.t("今天", "Today");
        }
        if (index == 1) {
            return Strings.t("明天", "Tomorrow");
        }
        int weekday = weekdayFromDate(date);
        switch (weekday) {
            case 0:
                return Strings.t("周六", "Sat");
            case 1:
                return Strings.t("周日", "Sun");
            case 2:
                return Strings.t("周一", "Mon");
            case 3:
                return Strings.t("周二", "Tue");
            case 4:
                return Strings.t("周三", "Wed");
            case 5:
                return Strings.t("周四", "Thu");
            case 6:
                return Strings.t("周五", "Fri");
            default:
                return "--";
        }
    }

    private int weekdayFromDate(String date) {
        if (date == null || date.length() < 10) {
            return -1;
        }
        try {
            int year = Integer.parseInt(date.substring(0, 4));
            int month = Integer.parseInt(date.substring(5, 7));
            int day = Integer.parseInt(date.substring(8, 10));
            int y = year;
            int m = month;
            if (m < 3) {
                m += 12;
                y -= 1;
            }
            int k = y % 100;
            int j = y / 100;
            int h = (day + (13 * (m + 1)) / 5 + k + k / 4 + j / 4 + 5 * j) % 7;
            return h < 0 ? h + 7 : h;
        } catch (Exception e) {
            return -1;
        }
    }

    // ------------------------------------------------------------------
    // Loading, error and footer
    // ------------------------------------------------------------------

    private void drawLoadingCard(Graphics g) {
        int cardW = 520;
        if (cardW > _w - 60) {
            cardW = _w - 60;
        }
        int cardH = 244;
        int cardX = (_w - cardW) / 2;
        int cardY = (56 + (_h - 40) - cardH) / 2;
        drawCard(g, cardX, cardY, cardW, cardH, 22);

        int cx = _w / 2;
        int spinnerY = cardY + 58;
        int start = (int) ((System.currentTimeMillis() / 5L) % 360L);
        g.setGlobalAlpha(255);
        g.setColor(_accent);
        for (int radius = 15; radius <= 18; radius++) {
            g.drawArc(cx - radius, spinnerY - radius, radius * 2, radius * 2, start, 240);
        }
        g.setGlobalAlpha(110);
        g.setColor(WHITE);
        g.drawArc(cx - 17, spinnerY - 17, 34, 34, start + 180, 70);
        g.setGlobalAlpha(255);

        drawCenter(g, Strings.t("正在获取天气", "Loading weather"),
                cx, cardY + 120, _fontSection, WHITE);
        String place = _location != null ? _location.name : "";
        drawCenter(g, fitText(_fontBody, "Open-Meteo  ·  " + place, cardW - 50),
                cx, cardY + 154, _fontBody, TEXT_SOFT);
        drawCenter(g, Strings.t("正在连接实时天气服务，请稍候...",
                "Connecting to live weather, please wait..."),
                cx, cardY + 188, _fontSmall, TEXT_MUTED);
        g.setGlobalAlpha(255);
    }

    private void drawErrorCard(Graphics g) {
        int cardW = 552;
        if (cardW > _w - 60) {
            cardW = _w - 60;
        }
        int cardH = 310;
        int cardX = (_w - cardW) / 2;
        int cardY = (56 + (_h - 40) - cardH) / 2;
        drawCard(g, cardX, cardY, cardW, cardH, 22);

        int cx = _w / 2;
        drawCloud(g, cx - 6, cardY + 54, 0.78f, 0xE2E8F0);
        g.setGlobalAlpha(255);
        fillCircleI(g, cx + 36, cardY + 64, 12, 0xF87171);
        drawCenter(g, "!", cx + 36, cardY + 63, _fontValue, WHITE);

        drawCenter(g, Strings.t("天气加载失败", "Weather unavailable"),
                cx, cardY + 110, _fontErrorTitle, WHITE);
        String message = _error != null && _error.length() > 0
                ? _error : Strings.t("无法获取天气数据", "Unable to fetch weather data");
        drawWrappedCenter(g, message, cx, cardY + 142, _fontBody, TEXT_SOFT,
                cardW - 56, 24, 4);

        String locationLabel = _location != null
                ? Strings.t("当前城市: ", "City: ") + _location.name
                        + "  ·  " + _location.subtitle()
                : "";
        drawCenter(g, fitText(_fontSmall, locationLabel, cardW - 70),
                cx, cardY + 256, _fontSmall, TEXT_MUTED);
        drawCenter(g, Strings.t("点击屏幕或菜单键：刷新天气",
                "Tap screen or Menu: Refresh"), cx, cardY + 288,
                _fontBodyBold, _accent);
    }

    private void drawFooter(Graphics g) {
        int separatorY = _h - 32;
        g.setGlobalAlpha(30);
        g.setColor(WHITE);
        g.fillRect(16, separatorY, _w - 32, 1);
        g.setGlobalAlpha(255);

        int cy = _h - 15;
        String left;
        if (_loading) {
            left = _weather != null
                    ? Strings.t("正在刷新 Open-Meteo 天气数据...",
                            "Refreshing Open-Meteo weather...")
                    : Strings.t("正在连接 api.open-meteo.com ...",
                            "Connecting to api.open-meteo.com...");
        } else if (_error != null) {
            left = _weather != null
                    ? Strings.t("离线缓存 · ", "Cached · ") + _error
                    : Strings.t("连接失败 · 请检查网络后重试",
                            "Connection failed · Check network and retry");
        } else if (_weather != null) {
            left = Strings.t("数据来源 Open-Meteo.com  ·  更新于 ",
                    "Source Open-Meteo.com · Updated ") + formatTime(_weather.fetchedAt);
        } else {
            left = Strings.t("数据来源 Open-Meteo.com", "Source Open-Meteo.com");
        }

        String right = Strings.t("菜单键: 刷新 / 城市 / 语言",
                "Menu: Refresh / City / Language");
        int rightWidth = _fontTiny.getAdvance(right);
        left = fitText(_fontTiny, left, _w - 40 - rightWidth - 16);
        drawLeft(g, left, 20, cy, _fontTiny, 0xB7CCE0);
        drawRight(g, right, _w - 20, cy, _fontTiny, 0x9EB8CF);
    }

    // ------------------------------------------------------------------
    // Drawing helpers
    // ------------------------------------------------------------------

    private void drawCard(Graphics g, int x, int y, int w, int h, int radius) {
        g.setGlobalAlpha(70);
        g.setColor(0x020617);
        g.fillRoundRect(x, y + 3, w, h, radius, radius);
        g.setGlobalAlpha(78);
        g.setColor(0x071322);
        g.fillRoundRect(x, y, w, h, radius, radius);
        g.setGlobalAlpha(34);
        g.setColor(WHITE);
        g.drawRoundRect(x, y, w, h, radius, radius);
        g.setGlobalAlpha(18);
        g.setColor(WHITE);
        g.fillRoundRect(x + 2, y + 2, w - 4, 2, 2, 2);
        g.setGlobalAlpha(255);
    }

    private void drawLeft(Graphics g, String text, int x, int cy, Font font, int color) {
        g.setGlobalAlpha(255);
        g.setFont(font);
        g.setColor(color);
        g.drawText(text, x, cy, TEXT_LEFT);
    }

    private void drawRight(Graphics g, String text, int right, int cy, Font font, int color) {
        g.setGlobalAlpha(255);
        g.setFont(font);
        g.setColor(color);
        g.drawText(text, right - font.getAdvance(text), cy, TEXT_LEFT);
    }

    private void drawCenter(Graphics g, String text, int cx, int cy, Font font, int color) {
        g.setGlobalAlpha(255);
        g.setFont(font);
        g.setColor(color);
        g.drawText(text, cx - font.getAdvance(text) / 2, cy, TEXT_LEFT);
    }

    private void drawShadowLeft(Graphics g, String text, int x, int cy,
            Font font, int color, int offsetX, int offsetY) {
        g.setFont(font);
        g.setGlobalAlpha(85);
        g.setColor(0x001018);
        g.drawText(text, x + offsetX, cy + offsetY, TEXT_LEFT);
        g.setGlobalAlpha(255);
        g.setColor(color);
        g.drawText(text, x, cy, TEXT_LEFT);
    }

    private String fitText(Font font, String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (maxWidth <= 0) {
            return "";
        }
        if (font.getAdvance(text) <= maxWidth) {
            return text;
        }
        String dots = "...";
        int available = maxWidth - font.getAdvance(dots);
        if (available <= 0) {
            return "";
        }
        int end = text.length();
        while (end > 0 && font.getAdvance(text.substring(0, end)) > available) {
            end--;
        }
        return end > 0 ? text.substring(0, end) + dots : dots;
    }

    private void drawWrappedCenter(Graphics g, String text, int cx, int startY,
            Font font, int color, int maxWidth, int lineHeight, int maxLines) {
        if (text == null) {
            text = "";
        }
        StringBuffer line = new StringBuffer();
        int lineWidth = 0;
        int lines = 0;
        int y = startY;
        int i = 0;
        while (i < text.length() && lines < maxLines) {
            char c = text.charAt(i);
            if (c == '\n') {
                drawCenter(g, line.toString(), cx, y, font, color);
                lines++;
                y += lineHeight;
                line.setLength(0);
                lineWidth = 0;
                i++;
                continue;
            }
            int charWidth = font.getAdvance(c);
            if (lineWidth + charWidth > maxWidth && line.length() > 0) {
                drawCenter(g, line.toString(), cx, y, font, color);
                lines++;
                y += lineHeight;
                line.setLength(0);
                lineWidth = 0;
                if (c == ' ') {
                    i++;
                    continue;
                }
            }
            line.append(c);
            lineWidth += charWidth;
            i++;
        }
        if (line.length() > 0 && lines < maxLines) {
            String finalLine = line.toString();
            if (i < text.length()) {
                while (finalLine.length() > 0
                        && font.getAdvance(finalLine + "...") > maxWidth) {
                    finalLine = finalLine.substring(0, finalLine.length() - 1);
                }
                finalLine = finalLine + "...";
            }
            drawCenter(g, finalLine, cx, y, font, color);
        }
    }

    // ------------------------------------------------------------------
    // Procedural weather icons
    // ------------------------------------------------------------------

    private void drawWeatherIcon(Graphics g, int code, int isDay, int cx, int cy, int size) {
        float s = size / 100.0f;

        if (code == 0) {
            if (isDay == 0) {
                drawMoon(g, cx, cy, s);
            } else {
                drawSun(g, cx, cy, s);
            }
            g.setGlobalAlpha(255);
            return;
        }

        if (code == 1 || code == 2) {
            if (isDay == 0) {
                drawMoon(g, cx - 15 * s, cy - 14 * s, s * 0.72f);
            } else {
                drawSun(g, cx - 16 * s, cy - 15 * s, s * 0.72f);
            }
            drawCloud(g, cx + 7 * s, cy + 9 * s, s * 0.82f, 0xF8FAFC);
            g.setGlobalAlpha(255);
            return;
        }

        if (code == 3) {
            drawCloud(g, cx + 10 * s, cy - 10 * s, s * 0.78f, 0xCFD9E6);
            drawCloud(g, cx - 3 * s, cy + 8 * s, s * 0.92f, 0xF8FAFC);
            g.setGlobalAlpha(255);
            return;
        }

        if (code == 45 || code == 48) {
            drawCloud(g, cx, cy - 10 * s, s * 0.80f, 0xE2E8F0);
            int thickness = lineThickness(size);
            int fogColor = 0xDAE8F5;
            drawThickLine(g, cx - 28 * s, cy + 17 * s, cx + 20 * s, cy + 17 * s,
                    thickness, fogColor);
            drawThickLine(g, cx - 20 * s, cy + 27 * s, cx + 28 * s, cy + 27 * s,
                    thickness, fogColor);
            drawThickLine(g, cx - 26 * s, cy + 37 * s, cx + 16 * s, cy + 37 * s,
                    thickness, fogColor);
            g.setGlobalAlpha(255);
            return;
        }

        if (code == 71 || code == 73 || code == 75 || code == 77
                || code == 85 || code == 86) {
            drawCloud(g, cx, cy - 6 * s, s * 0.86f, 0xF8FAFC);
            int flakeColor = 0xE0F2FE;
            int thickness = lineThickness(size);
            drawSnowflake(g, cx - 18 * s, cy + 28 * s, 7 * s, thickness, flakeColor);
            drawSnowflake(g, cx, cy + 34 * s, 7 * s, thickness, flakeColor);
            drawSnowflake(g, cx + 18 * s, cy + 28 * s, 7 * s, thickness, flakeColor);
            g.setGlobalAlpha(255);
            return;
        }

        if (code == 95 || code == 96 || code == 97 || code == 99) {
            drawCloud(g, cx, cy - 8 * s, s * 0.86f, 0xB8C4D6);
            int boltColor = 0xFDE047;
            int thickness = lineThickness(size) + 1;
            drawThickLine(g, cx + 3 * s, cy + 8 * s, cx - 8 * s, cy + 24 * s,
                    thickness, boltColor);
            drawThickLine(g, cx - 8 * s, cy + 24 * s, cx + 5 * s, cy + 24 * s,
                    thickness, boltColor);
            drawThickLine(g, cx + 5 * s, cy + 24 * s, cx - 7 * s, cy + 42 * s,
                    thickness, boltColor);
            g.setGlobalAlpha(255);
            return;
        }

        drawCloud(g, cx, cy - 6 * s, s * 0.88f,
                isDay == 0 ? 0xD7E2EF : 0xF8FAFC);
        int drops = 2;
        if (code == 53 || code == 55 || code == 63 || code == 65
                || code == 81 || code == 82) {
            drops = 3;
        }
        if (code == 65 || code == 82) {
            drops = 4;
        }
        int dropLength = 13;
        if (code == 51 || code == 53 || code == 55 || code == 56 || code == 57) {
            dropLength = 7;
        }
        float startX = cx - (drops - 1) * 6 * s;
        float y1 = cy + 17 * s;
        float y2 = y1 + dropLength * s;
        for (int i = 0; i < drops; i++) {
            float dx = startX + i * 12 * s;
            drawThickLine(g, dx, y1, dx - 3 * s, y2, lineThickness(size), 0x7DD3FC);
        }
        g.setGlobalAlpha(255);
    }

    private int lineThickness(int size) {
        return size >= 80 ? 3 : 2;
    }

    private void drawSun(Graphics g, float cx, float cy, float s) {
        g.setGlobalAlpha(20);
        fillCircleI(g, cx, cy, 40 * s, 0xFDE68A);
        g.setGlobalAlpha(34);
        fillCircleI(g, cx, cy, 31 * s, 0xFDE68A);
        g.setGlobalAlpha(255);

        int thickness = s >= 0.8f ? 3 : 2;
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0;
            float x1 = cx + (float) (Math.cos(angle) * 27 * s);
            float y1 = cy + (float) (Math.sin(angle) * 27 * s);
            float x2 = cx + (float) (Math.cos(angle) * 37 * s);
            float y2 = cy + (float) (Math.sin(angle) * 37 * s);
            drawThickLine(g, x1, y1, x2, y2, thickness, 0xFDE68A);
        }

        fillCircleI(g, cx, cy, 21 * s, 0xFDE68A);
        fillCircleI(g, cx, cy, 16.5f * s, 0xFEF3C7);
        g.setGlobalAlpha(90);
        fillCircleI(g, cx - 6 * s, cy - 6 * s, 5 * s, WHITE);
        g.setGlobalAlpha(255);
    }

    private void drawMoon(Graphics g, float cx, float cy, float s) {
        g.setGlobalAlpha(22);
        fillCircleI(g, cx, cy, 40 * s, 0xA5B4FC);
        g.setGlobalAlpha(15);
        fillCircleI(g, cx, cy, 48 * s, 0xA5B4FC);
        g.setGlobalAlpha(255);

        fillCircleI(g, cx, cy, 22 * s, 0xF8FAFC);
        g.setGlobalAlpha(60);
        fillCircleI(g, cx + 7 * s, cy - 5 * s, 5 * s, 0x94A3B8);
        fillCircleI(g, cx - 8 * s, cy + 6 * s, 4 * s, 0x94A3B8);
        fillCircleI(g, cx - 3 * s, cy - 11 * s, 3 * s, 0x94A3B8);
        g.setGlobalAlpha(255);
        g.setGlobalAlpha(85);
        fillCircleI(g, cx - 7 * s, cy - 7 * s, 4 * s, WHITE);
        g.setGlobalAlpha(255);
    }

    private void drawCloud(Graphics g, float cx, float cy, float s, int color) {
        g.setGlobalAlpha(50);
        drawCloudShape(g, cx + 2 * s, cy + 3 * s, s, 0x020617);
        g.setGlobalAlpha(255);
        drawCloudShape(g, cx, cy, s, color);
    }

    private void drawCloudShape(Graphics g, float cx, float cy, float s, int color) {
        fillCircleI(g, cx - 18 * s, cy + 4 * s, 15 * s, color);
        fillCircleI(g, cx - 4 * s, cy - 5 * s, 20 * s, color);
        fillCircleI(g, cx + 14 * s, cy - 2 * s, 16 * s, color);
        fillCircleI(g, cx + 24 * s, cy + 5 * s, 12 * s, color);
        g.setColor(color);
        int rx = (int) (cx - 31 * s);
        int ry = (int) (cy + 2 * s);
        int rw = (int) (64 * s);
        int rh = (int) (19 * s);
        int radius = (int) (10 * s);
        g.fillRoundRect(rx, ry, rw, rh, radius, radius);
    }

    private void drawSnowflake(Graphics g, float cx, float cy, float radius,
            int thickness, int color) {
        for (int i = 0; i < 3; i++) {
            double angle = Math.PI * i / 3.0;
            float dx = (float) (Math.cos(angle) * radius);
            float dy = (float) (Math.sin(angle) * radius);
            drawThickLine(g, cx - dx, cy - dy, cx + dx, cy + dy, thickness, color);
        }
    }

    private void drawThickLine(Graphics g, float x1, float y1, float x2, float y2,
            int thickness, int color) {
        g.setGlobalAlpha(255);
        g.setColor(color);
        if (thickness < 1) {
            thickness = 1;
        }
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.001f) {
            return;
        }
        float nx = -dy / length;
        float ny = dx / length;
        for (int i = 0; i < thickness; i++) {
            float offset = i - (thickness - 1) / 2.0f;
            g.drawLine((int) (x1 + nx * offset + 0.5f),
                    (int) (y1 + ny * offset + 0.5f),
                    (int) (x2 + nx * offset + 0.5f),
                    (int) (y2 + ny * offset + 0.5f));
        }
    }

    private void fillCircleI(Graphics g, float cx, float cy, float radius, int color) {
        int r = roundInt(radius);
        if (r < 1) {
            r = 1;
        }
        int x = roundInt(cx);
        int y = roundInt(cy);
        g.setColor(color);
        g.fillArc(x - r, y - r, r * 2, r * 2, 0, 360);
    }

    private static int roundInt(double value) {
        return (int) (value >= 0.0 ? value + 0.5 : value - 0.5);
    }

    // ------------------------------------------------------------------
    // Units and formatting
    // ------------------------------------------------------------------

    private int convertedTemp(double celsius) {
        if (_settings.isImperial()) {
            return roundInt(celsius * 9.0 / 5.0 + 32.0);
        }
        return roundInt(celsius);
    }

    private String temp(double celsius) {
        int value = convertedTemp(celsius);
        return (value < 0 ? "-" + (-value) : String.valueOf(value)) + "°";
    }

    private String formatWind(double kmh) {
        double value = _settings.isImperial() ? kmh * 0.621371 : kmh;
        return String.valueOf(roundInt(value));
    }

    private String windUnit() {
        return _settings.isImperial() ? "mph" : "km/h";
    }

    private String formatDecimal(double value) {
        int tenths = roundInt(value * 10.0);
        if (tenths < 0) {
            tenths = 0;
        }
        return (tenths / 10) + "." + (tenths % 10);
    }

    private String precipUnit() {
        return _settings.isImperial() ? "in" : "mm";
    }

    private String formatTime(long time) {
        if (time <= 0) {
            return "--:--";
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(new Date(time));
        int month = calendar.get(Calendar.MONTH) + 1;
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);
        return two(month) + "-" + two(day) + " " + two(hour) + ":" + two(minute);
    }

    private String two(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }
}
