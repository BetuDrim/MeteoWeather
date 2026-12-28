import java.util.Vector;

final class Location {
    final String name;
    final String admin1;
    final String country;
    final double latitude;
    final double longitude;

    Location(String name, String admin1, String country, double latitude, double longitude) {
        this.name = name != null ? name : "";
        this.admin1 = admin1 != null ? admin1 : "";
        this.country = country != null ? country : "";
        this.latitude = latitude;
        this.longitude = longitude;
    }

    String subtitle() {
        StringBuffer buffer = new StringBuffer();
        if (admin1.length() > 0 && !admin1.equals(name)) {
            buffer.append(admin1);
        }
        if (country.length() > 0 && !country.equals(admin1)) {
            if (buffer.length() > 0) {
                buffer.append(" · ");
            }
            buffer.append(country);
        }
        if (buffer.length() == 0) {
            buffer.append("Open-Meteo");
        }
        return buffer.toString();
    }

    String coordinates() {
        return formatCoordinate(latitude) + ", " + formatCoordinate(longitude);
    }

    String listLabel() {
        return name + "  ·  " + subtitle() + "  (" + coordinates() + ")";
    }

    Location localized(boolean english) {
        Vector cities = quickCities(english);
        for (int i = 0; i < cities.size(); i++) {
            Location city = (Location) cities.elementAt(i);
            if (formatCoordinate(city.latitude).equals(formatCoordinate(latitude))
                    && formatCoordinate(city.longitude).equals(formatCoordinate(longitude))) {
                return city;
            }
        }
        return this;
    }

    public String toString() {
        return listLabel();
    }

    static String formatCoordinate(double value) {
        boolean negative = value < 0;
        double abs = negative ? -value : value;
        long scaled = (long) (abs * 10000.0 + 0.5);
        long whole = scaled / 10000;
        long fraction = scaled % 10000;
        StringBuffer buffer = new StringBuffer();
        if (negative) {
            buffer.append('-');
        }
        buffer.append(Long.toString(whole)).append('.');
        String frac = Long.toString(fraction);
        for (int i = frac.length(); i < 4; i++) {
            buffer.append('0');
        }
        buffer.append(frac);
        return buffer.toString();
    }

    static Location defaultLocation() {
        return defaultLocation(Strings.isEnglish());
    }

    static Location defaultLocation(boolean english) {
        if (english) {
            return new Location("Beijing", "China", "China", 39.9042, 116.4074);
        }
        return new Location("北京", "北京市", "中国", 39.9042, 116.4074);
    }

    static Vector quickCities() {
        return quickCities(Strings.isEnglish());
    }

    static Vector quickCities(boolean english) {
        Vector cities = new Vector();
        if (english) {
            cities.addElement(new Location("Beijing", "China", "China", 39.9042, 116.4074));
            cities.addElement(new Location("Shanghai", "China", "China", 31.2304, 121.4737));
            cities.addElement(new Location("Guangzhou", "China", "China", 23.1291, 113.2644));
            cities.addElement(new Location("Shenzhen", "China", "China", 22.5431, 114.0579));
            cities.addElement(new Location("Chengdu", "China", "China", 30.5728, 104.0668));
            cities.addElement(new Location("Hangzhou", "China", "China", 30.2741, 120.1551));
        } else {
            cities.addElement(new Location("北京", "北京市", "中国", 39.9042, 116.4074));
            cities.addElement(new Location("上海", "上海市", "中国", 31.2304, 121.4737));
            cities.addElement(new Location("广州", "广东省", "中国", 23.1291, 113.2644));
            cities.addElement(new Location("深圳", "广东省", "中国", 22.5431, 114.0579));
            cities.addElement(new Location("成都", "四川省", "中国", 30.5728, 104.0668));
            cities.addElement(new Location("杭州", "浙江省", "中国", 30.2741, 120.1551));
        }
        return cities;
    }
}
