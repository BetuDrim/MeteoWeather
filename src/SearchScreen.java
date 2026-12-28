import java.util.Vector;

import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.FieldChangeListener;
import net.rim.device.api.ui.UiApplication;
import net.rim.device.api.ui.component.ButtonField;
import net.rim.device.api.ui.component.EditField;
import net.rim.device.api.ui.component.LabelField;
import net.rim.device.api.ui.container.HorizontalFieldManager;
import net.rim.device.api.ui.container.MainScreen;
import net.rim.device.api.ui.container.VerticalFieldManager;

/**
 * City selection screen with quick-pick Chinese cities and Open-Meteo
 * geocoding search.
 */
final class SearchScreen extends MainScreen {
    private final WeatherScreen _parent;
    private final EditField _query;
    private final ButtonField _searchButton;
    private final LabelField _status;
    private final VerticalFieldManager _results;
    private int _generation;
    private boolean _searching;

    SearchScreen(WeatherScreen parent) {
        super();
        _parent = parent;
        setTitle(Strings.t("选择城市", "Choose City"));

        add(new LabelField(Strings.t(
                "输入城市名，支持中文或英文；也可以直接选择常用城市。",
                "Enter a city in Chinese or English, or pick a popular city below."),
                Field.USE_ALL_WIDTH));
        add(new LabelField(Strings.t("常用城市", "Popular Cities")));
        addQuickCities();
        add(new LabelField(Strings.t("城市搜索", "City Search")));

        _query = new EditField("", "", 40, EditField.FILTER_DEFAULT) {
            protected boolean keyChar(char key, int status, int time) {
                if (key == '\n' || key == '\r') {
                    doSearch();
                    return true;
                }
                return super.keyChar(key, status, time);
            }
        };
        add(_query);

        _searchButton = new ButtonField(Strings.t("搜索", "Search"),
                ButtonField.CONSUME_CLICK);
        _searchButton.setChangeListener(new FieldChangeListener() {
            public void fieldChanged(Field field, int context) {
                doSearch();
            }
        });
        add(_searchButton);

        _status = new LabelField(Strings.t("请输入城市名称",
                "Enter a city name"));
        add(_status);

        _results = new VerticalFieldManager();
        add(_results);
    }

    private void addQuickCities() {
        Vector cities = Location.quickCities();
        HorizontalFieldManager row1 = new HorizontalFieldManager();
        HorizontalFieldManager row2 = new HorizontalFieldManager();
        for (int i = 0; i < cities.size(); i++) {
            final Location city = (Location) cities.elementAt(i);
            String label = city.name;
            if (!Strings.isEnglish() && city.admin1.length() > 0) {
                label = label + " · " + city.admin1;
            }
            ButtonField button = new ButtonField(label,
                    ButtonField.CONSUME_CLICK);
            button.setChangeListener(new FieldChangeListener() {
                public void fieldChanged(Field field, int context) {
                    chooseLocation(city);
                }
            });
            if (i < 3) {
                row1.add(button);
            } else {
                row2.add(button);
            }
        }
        add(row1);
        add(row2);
    }

    private void doSearch() {
        if (_searching) {
            return;
        }
        final String query = _query.getText().trim();
        if (query.length() == 0) {
            _status.setText(Strings.t("请输入城市名称", "Enter a city name"));
            return;
        }

        _searching = true;
        final int generation = ++_generation;
        _searchButton.setLabel(Strings.t("搜索中...", "Searching..."));
        _status.setText(Strings.t("正在搜索“", "Searching for “") + query
                + Strings.t("”...", "”..."));
        _results.deleteAll();

        Thread worker = new Thread(new Runnable() {
            public void run() {
                Vector found = null;
                String errorMessage = null;
                try {
                    found = WeatherClient.searchCities(query);
                } catch (WeatherException e) {
                    errorMessage = e.getMessage();
                } catch (Exception e) {
                    String detail = e.getMessage();
                    errorMessage = Strings.t("搜索失败", "Search failed")
                            + (detail != null && detail.length() > 0
                                    ? Strings.t("：", ": ") + detail : "");
                }

                final Vector result = found;
                final String failure = errorMessage;
                UiApplication app = UiApplication.getUiApplication();
                if (app != null) {
                    app.invokeLater(new Runnable() {
                        public void run() {
                            applySearchResult(generation, query, result, failure);
                        }
                    });
                }
            }
        }, "MeteoWeather-Search");
        worker.setPriority(Thread.NORM_PRIORITY - 1);
        worker.start();
    }

    private void applySearchResult(int generation, String query, Vector result,
            String failure) {
        if (generation != _generation) {
            return;
        }
        _searching = false;
        _searchButton.setLabel(Strings.t("搜索", "Search"));

        if (failure != null && failure.length() > 0) {
            _status.setText(Strings.t("“", "Search failed for “") + query
                    + Strings.t("”搜索失败：", "”: ") + failure);
            return;
        }

        int count = result != null ? result.size() : 0;
        if (count == 0) {
            _status.setText(Strings.t("未找到“", "No matches for “") + query
                    + Strings.t("”，请尝试其他名称", "”. Try another name."));
            return;
        }

        _status.setText(Strings.isEnglish()
                ? "Found " + count + (count == 1 ? " result" : " results")
                        + ". Tap to choose."
                : "找到 " + count + " 个结果，点击选择城市");
        for (int i = 0; i < count; i++) {
            final Location location = (Location) result.elementAt(i);
            ButtonField button = new ButtonField(location.listLabel(),
                    ButtonField.CONSUME_CLICK);
            button.setChangeListener(new FieldChangeListener() {
                public void fieldChanged(Field field, int context) {
                    chooseLocation(location);
                }
            });
            _results.add(button);
        }
    }

    private void chooseLocation(Location location) {
        _generation++;
        _parent.selectLocation(location);
        UiApplication.getUiApplication().popScreen(this);
    }

    public boolean onClose() {
        _generation++;
        return super.onClose();
    }
}
