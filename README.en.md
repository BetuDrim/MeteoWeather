# MeteoWeather

[简体中文](README.md) | [English](README.en.md)

A weather app for BlackBerry OS 7.1 (Bold 9900, 640×480), powered by [Open-Meteo](https://open-meteo.com/) with no API key required.

## Features

- Current weather and 7-day forecast
- City search and popular-city shortcuts
- Celsius / Fahrenheit toggle
- Instant Chinese / English interface switching with persisted language setting
- Offline weather cache
- Standard ALX and Web / OTA (JAD + COD) packages

## Build and Install

Built with the BlackBerry JDE 7.1 component pack:

```text
src/                          Java source
res/img/icon.png              App icon
BlackBerry_App_Descriptor.xml App descriptor
build/Standard/               Standard package (MeteoWeather.alx)
build/Web/7.1.0/              Web / OTA package (MeteoWeather.jad + MeteoWeather.cod)
docs/                         Ready-to-deploy OTA page and Web install files
```

- Standard install: use `build/Standard/MeteoWeather.alx`
- OTA install: deploy `docs/` to a web server, then open `docs/Web/MeteoWeather.jad` (or its hosted URL) in a BlackBerry browser

## Data Source

Weather and geocoding data are provided by Open-Meteo.

## License

Released under the [MIT License](LICENSE).
