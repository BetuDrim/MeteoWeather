# 莓天气 MeteoWeather

[简体中文](README.md) | [English](README.en.md)

面向 BlackBerry OS 7.1（Bold 9900，640×480）的天气应用，数据来自 [Open-Meteo](https://open-meteo.com/)，无需 API Key。

## 功能

- 实时天气与未来 7 天预报
- 城市搜索与常用城市快捷入口
- 摄氏度 / 华氏度切换
- 中英文界面即时切换，语言设置持久化保存
- 天气数据离线缓存
- 支持 Standard ALX 与 Web / OTA（JAD + COD）两种安装包

## 构建与安装

使用 BlackBerry JDE 7.1 组件包构建：

```text
src/                          Java 源码
res/img/icon.png              应用图标
BlackBerry_App_Descriptor.xml 应用描述文件
build/Standard/               Standard 安装包（MeteoWeather.alx）
build/Web/7.1.0/              Web / OTA 安装包（MeteoWeather.jad + MeteoWeather.cod）
docs/                         可直接部署的 OTA 下载页面与 Web 安装文件
```

- Standard 安装：使用 `build/Standard/MeteoWeather.alx`
- OTA 安装：将 `docs/` 部署到 Web 服务器后，用 BlackBerry 浏览器打开 `docs/Web/MeteoWeather.jad`（或对应的 Web 地址）

## 数据来源

天气与地理编码数据由 Open-Meteo 提供。

## 开源协议

本项目采用 [MIT License](LICENSE) 开源。
