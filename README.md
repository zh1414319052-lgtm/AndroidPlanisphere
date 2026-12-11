# 星座盘（Planisphere）浩科社区优化版

> **当前正式版本**：`1.13.1-haoke.1`（`versionCode = 17`）  
> **官方发布与安装包下载页**：[https://www.haoke.org/software/e29c082721f01c3a](https://www.haoke.org/software/e29c082721f01c3a)  
> **许可证**：GNU General Public License v3.0 or later（`GPL-3.0-or-later`，详见 [`LICENSE`](LICENSE)）  
> **上游项目**：[tengel/AndroidPlanisphere](https://github.com/tengel/AndroidPlanisphere) `v1.13.1`（原作者 Timo Engel）

---

## 简介（中文）

《星座盘（Planisphere）》浩科社区优化版是一款免费开源、核心观星能力完全离线运行的安卓星图应用，基于上游 `AndroidPlanisphere 1.13.1` 二次优化而成。

### 保留的上游核心能力
- 按任意日期、时间与地球观测经纬度（支持固定经纬度或设备 GPS）离线计算全天星空布局。
- 展示太阳、月亮、八大行星、9,000 余颗亮星、88 星座（连线、边界、多语名称）、地平线、天球赤道、黄道、地平/赤道坐标网格。
- 长按星图查看附近天体列表及天体详细参数（方位角、高度角、赤经/赤纬、本地与 UTC 升降时间、距离与月相）。

### `1.13.1-haoke.1` 浩科优化版新增与改进
1. **完整中英文双语与系统首选语言跟随**：遵循操作系统首选语言列表第一项（任意 `zh*` 映射简体中文「星座盘」，`en*` 及其他语言回退英文 `Planisphere`），226 条界面文案中英 100% 齐平，补齐 **238 颗高频亮星规范简体中文名** 与全部 **88 星座简体中文名**。
2. **9 项离线观星功能增强**：
   - **离线天体与星座搜索定位高亮**：支持中/英/拉丁/缩写/HR/梅西耶编号检索太阳、月亮、行星、88 星座、110 个梅西耶天体与 9,000+ 亮星，单击居中缩放并显示高亮瞄准环与实时方位/高度角。
   - **全部 110 个梅西耶深空天体（M1–M110）**：内置星系、星团、星云、超新星遗迹标准天文符号绘制、独立开关、搜索与详情。
   - **「今晚天象」离线速览**：汇总日出日落、天文黑夜窗口、实时月相与下次满月/新月、八大行星可见状态及高空精选梅西耶天体。
   - **底部可折叠快捷时间条与延时播放**：支持 `-12h ~ +12h` 24 格刻度滑块、步进按钮、离线延时星空运转演示与一键回到现在。
   - **90 个内置城市与知名暗夜观测点预设 + 个人收藏**：覆盖国内外主要城市及暗夜观星基地，支持自定义收藏与本地持久化。
   - **双指中心缩放与双指旋转朝向 + 可选手机罗盘跟随**：零额外权限调用方向传感器，带圆周低通滤波防抖，退后台自动注销。
   - **挖掘星表隐藏物理字段**：支持 `B-V` 光谱真实色温显示开关，并在恒星详情展示光谱型与距地约略光年距离。
   - **0.1 等精细视星等调节与真实月相图形绘制**：`0.0–8.5 mag`（0.1 等步进）滑块附 4 档环境预设，月亮按真实相位与盈亏方向绘制。
3. **「复古星图博物志」全套视觉重制与同风格图标**：提供浅色档案纸、深色普鲁士暗夜与纯黑 OLED 夜间红光护眼三套主题、360° 精雕刻度星盘、统一风格弹窗/底部弹层与适配 Android Adaptive Icon 安全区的星盘图标。
4. **上游稳定性修复**：修复非法坐标/设置输入崩溃、重启丢失手动固定时间、主线程误降级、GPS 权限与 Activity 泄漏、旋转坐标反算及 360° 刻度环方位符号等缺陷。
5. **浩科 Android v2 签名版本更新提醒**：使用独立包名 `org.tengel.planisphere.haoke` 与官方原版共存；仅在前台或手动点击「检查浩科版更新」时向单域 `https://haoke.org` 请求 Ed25519 签名版本清单，无账号、无广告、无遥测，仅通过用户点击在外部浏览器打开下载页。

### 正式版安装包信息与系统要求
- **下载地址**：[浩科工具站 · 星座盘详情页](https://www.haoke.org/software/e29c082721f01c3a)
- **系统要求**：Android 5.0 及以上（`minSdk 21`，`targetSdk 35`），纯 Java 通用包（支持 `arm64-v8a`、`armeabi-v7a`、`x86`、`x86_64`，无原生 ABI 限制）
- **应用标识**：`org.tengel.planisphere.haoke` ｜ `1.13.1-haoke.1`（`versionCode 17`）
- **文件大小**：`6,020,908` 字节（约 5.74 MB）
- **APK SHA-256**：`16ebbf36ae121587231601ee019e8674d532bc827eb125b8f4fd3c8b33bedb60`
- **发布签名证书 SHA-256（v1/v2/v3）**：`95484ddafc37c45913941ffd7df99f1bd5862c921a8820c8fcf6d7dba9cf7f6a`

### 构建与验证说明
- **本地构建与单测**（需 JDK 17/21 与 Android SDK 35）：
  ```bash
  ./gradlew testReleaseUnitTest
  # 正式签名构建通过环境变量传入外部密钥库（仓库内不含任何私钥或密码）：
  # HAOKE_RELEASE_STORE_FILE / HAOKE_RELEASE_KEY_ALIAS / HAOKE_RELEASE_STORE_PASS / HAOKE_RELEASE_KEY_PASS
  ./gradlew assembleRelease
  ```
- **已执行验证**：
  - 自动化单元测试（`testReleaseUnitTest` / `testQaUnitTest`）：**27/27 通过**（包含双语解析、天体/刻度环方位计算、RFC 8032 Ed25519 验签与 Android v2 签名更新状态机测试）。
  - 线上签名 Feed 验签：已通过官方 v2 SDK 与本应用 Java 验签器双重实签验证。
  - 包体与签名核验：`apksigner verify`（v1/v2/v3）、`zipalign` 与归档安全审查通过。
  - 历史模拟器测试：接入更新模块前的同 UI/功能 QA 包已在 MuMu Android 12 模拟器完成整窗视觉与核心功能复测。
- **已知限制与未测边界**：
  - 本版正式 APK 尚未在物理安卓真机上实装运行验收，亦未运行 `lintRelease`（构建环境离线/TLS 限制）。
  - 无磁力计/方向传感器的设备无法启用「罗盘跟随」，将回退为手动双指旋转。

---

## English Overview

**Planisphere (Haoke Community Optimized Edition, `v1.13.1-haoke.1` / `versionCode 17`)** is a free, open-source (`GPL-3.0-or-later`) Android sky chart built upon upstream [tengel/AndroidPlanisphere](https://github.com/tengel/AndroidPlanisphere) `v1.13.1` by Timo Engel.

- **Official Download Page**: [https://www.haoke.org/software/e29c082721f01c3a](https://www.haoke.org/software/e29c082721f01c3a)
- **Package ID / Version**: `org.tengel.planisphere.haoke` · `1.13.1-haoke.1` (`versionCode 17`)
- **Compatibility**: Android 5.0+ (`minSdk 21`, `targetSdk 35`), universal pure-Java APK (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`)
- **APK Size / SHA-256**: `6,020,908` bytes · `16ebbf36ae121587231601ee019e8674d532bc827eb125b8f4fd3c8b33bedb60`
- **Release Signing Certificate SHA-256 (v1/v2/v3)**: `95484ddafc37c45913941ffd7df99f1bd5862c921a8820c8fcf6d7dba9cf7f6a`

### What Changed in `1.13.1-haoke.1`
- **Full Chinese/English UI** strictly following the OS primary language (226 balanced strings, 238 standard Chinese bright-star names, 88 constellations).
- **9 New Offline Stargazing Features**: celestial search & animated target lock, complete Messier DSO catalog (M1–M110), Tonight's Sky digest, collapsible quick time bar & timelapse playback, 90 city & dark-sky presets + favorites, two-finger zoom/rotation & optional compass follow, B-V spectral star colors & distance, 0.1-mag fine limiting magnitude slider (0.0–8.5 mag), and rendered moon phases.
- **Vintage Celestial Atlas UI & Icon**: Light Parchment, Dark Prussian Night, and AMOLED Night Red themes with a 360° graduated bezel and matching adaptive icon.
- **Stability Fixes**: input range validation, fixed-time persistence across restarts, GPS runtime permission & lifecycle cleanup, bezel orientation fix, and safer native About dialog.
- **Haoke Android v2 Signed Update Notifications**: pure-Java RFC 8032 Ed25519 signature verification over single-domain HTTPS (`https://haoke.org`), no account, no ads, no telemetry; user-clicked external browser links only.
- **Verification**: 27/27 JVM unit tests passing (`testReleaseUnitTest` / `testQaUnitTest`), live v2 signed feed verified by both the official SDK and the app's Java validator, `apksigner` v1/v2/v3 + `zipalign` passing; physical-device test and `lintRelease` not run in this environment.

---

## Third-Party Components & Attribution

This software preserves all upstream attribution and incorporates the following third-party data and references:

- **Upstream Application**: `AndroidPlanisphere` v1.13.1, Copyright (C) 2020 Timo Engel (`GPL-3.0-or-later`), https://github.com/tengel/AndroidPlanisphere
- **bs_catalog.txt, bs_notes, bs_readme**: The Bright Star Catalogue, 5th Revised Ed. (Preliminary Version), Hoffleit D., Warren Jr W.H. (Astronomical Data Center, NSSDC/ADC, 1991), http://cdsarc.u-strasbg.fr/viz-bin/Cat?V/50
- **constellation_lines.dat**: Copyright (c) 2005–2020, Marc van der Sluys, http://hemel.waarnemen.com, CC BY-SA 4.0, https://github.com/hemel-waarnemen-com/Constellation-lines
- **constellation_names.txt**: International Astronomical Union (https://www.iau.org/public/themes/constellations/) & Wikipedia Liste der Sternbilder (https://de.wikipedia.org/wiki/Liste_der_Sternbilder)
- **star_names.txt**: Naming Stars, International Astronomical Union, https://www.iau.org/public/themes/naming_stars/
- **horizons_jupiter.csv, horizons_neptune.csv, horizons_saturn.csv, horizons_uranus.csv**: Jet Propulsion Laboratory, HORIZONS System, https://ssd.jpl.nasa.gov/?horizons
- **Calculations**: Montenbruck O., *Grundlagen der Ephemeridenrechnung*, Spektrum Akademischer Verlag, München, 7. Auflage (2005)
- **Upstream Translators**: sguinetti (es), milouse (fr), FTno (nb), marssi (zh-TW), polito, bonetti (it), and detorxis (ru)
