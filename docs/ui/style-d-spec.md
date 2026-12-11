# 星座盘 (Planisphere) · 方案 D「复古星图博物志」UI 与动效规格

> 选定风格：方案 D（Vintage Celestial Atlas / 复古星图博物志）  
> 目标平台：Android（API 21–35，原栈 Java + AndroidX Material + Canvas）  
> 主题覆盖：`AppThemeLight`（浅色·博物志默认）、`AppThemeDark`（深色·普鲁士暗夜版画）、`AppThemeNight`（夜间红光护眼）  
> 桌面小组件：当前无（保持范围，不虚构未要求的小组件）  
> 商用字体策略：使用 Android 系统内置可商用 Noto 字体族（`Typeface.SERIF` 用于标题/方位铭牌/标本卡首题，`Typeface.SANS_SERIF` + `tnum` 等宽数字用于坐标/星等/时间参数），避免嵌入未核实商业字体或无谓增大包体。

## 1. 共享视觉参数（映射至 `attrs_draw_area.xml` + `colors.xml` + `styles.xml`）

| 语义角色 | 浅色·博物志 (`AppThemeLight`) | 深色·普鲁士暗夜 (`AppThemeDark`) | 夜间红光 (`AppThemeNight`) |
| --- | --- | --- | --- |
| 页面纸面底 (`atlasPageBg`) | `#F4EFE4` | `#0D1829` | `#000000` |
| 卡片/弹层底 (`atlasSurfaceCard`) | `#FAF6ED` | `#132238` | `#120405` |
| 次级底色 (`atlasSurfaceSubtle`) | `#EFE8DA` | `#192B45` | `#1C0708` |
| 细框线 (`atlasHairline`) | `#D5CBB8` | `#2F425B` | `#5A1317` |
| 双细线栏 (`atlasDoubleRule`) | `#C9BFA9` | `#4C4A40` | `#6E181D` |
| 主墨色文字 (`atlasInkPrimary`) | `#23201B` | `#EFE7D6` | `#E53935` |
| 次墨色文字 (`atlasInkSecondary`) | `#6B6254` | `#9EABC0` | `#9E2A2B` |
| 陶红主色 (`atlasAccent`) | `#C25438` | `#D86A4C` | `#FF5252` |
| 陶红柔底 (`atlasAccentSoft`) | `#F3DFD7` | `#3A2422` | `#330A0C` |
| 赭金点缀 (`atlasGold`) | `#B6893A` | `#CFA052` | `#B71C1C` |
| 普鲁士蓝星盘 (`atlasPlateBg`) | `#162A45` | `#091322` | `#000000` |
| 刻度环底 (`atlasBezelBg`) | `#EDE5D5` | `#122033` | `#0D0304` |
| 刻度环描边 (`atlasBezelStroke`) | `#B8AC96` | `#6B5A3E` | `#6E181D` |

## 2. 界面与弹窗覆盖清单

- **主界面 (`S01`)**：`activity_main.xml` + `content_main.xml` + `DrawArea` + `ChartObject`（博物志编辑顶栏 + 双细线分隔 + 普鲁士蓝圆盘版画 + 360° 精雕刻度环与四向衬线铭牌 + 底部浮动朝向胶囊 + 底部折叠式纸感快捷时间卡与刻度滑块）。
- **底部弹层 (`BottomSheetDialog`)**：`SearchDialog (D01)`、`TonightDialog (D02)`、`MagnitudeDialog (D04 含 0.1 等刻度滑块、4 预设、常用图层开关与三主题切换)`、`AtlasMenuSheet`（整合全部菜单入口）。
- **博物馆标本卡与统一风格弹窗**：`ObjectDetailsDialog (D03 含普鲁士蓝标本首图、3 列核心指标条、星表参数清单与“在星图定位”按钮)`、`ObjectsNearbyDialog`、`DisplayOptionsDialog`、`LocationDialog`、`TimeDialog`、`ThemeDialog`、`SettingsDialog`、`InfoDialog`（保留 GPL-3.0 声明与浩科工具站外部链接）。

## 3. 原生 Android 动效规格（均遵守系统减少动态效果）

| ID | 对象 | 目的 | 触发与变化 | 参数与中断策略 | 减少动态替代 |
| --- | --- | --- | --- | --- | --- |
| `M01` | `quickTimeBar` | 解释快捷时间条展开/收起空间关系 | 点击时间条入口或 `×`：`translationY` + `alpha` | 展开 `240ms` Decelerate / 收起 `180ms` Accelerate；快速连点立即 `animate().cancel()` 反向承接 | 直接切换 `VISIBLE/GONE` |
| `M02` | `DrawArea` 定位镜头与准星 | 搜索/今晚天象定位时建立空间连续性 | `focusOnTarget()`：平滑插值缩放至 ≥2.5× 并居中目标 + 准星轻柔呼吸脉冲 | 镜头 `380ms` Decelerate；用户触控立即中止动画由手势接管；呼吸脉冲随 `clearHighlight`/离屏释放 | 直接居中定格静态准星 |
| `M03` | `DrawArea` 双击复位 | 柔和回到全天圆盘全景 | 双击星图：平滑插值 `(scale, offsetX, offsetY)` 回 `(1.0, 0, 0)` | `280ms` Decelerate；触控立即打断 | 立即复位 |
| `M04` | `btnCompass` 罗盘态 | 明确传感器自动跟随开关反馈 | 点击罗盘按钮或手动双指接管：陶红圆形光晕淡入/缩放 | `180ms` Decelerate (`0.90 → 1.0`)；状态由业务字段驱动不依赖动画回调 | 直接切换着色与底圈 |
| `M05` | 底部弹层与标本卡 | 区分临时查检层与主星图 | 打开/关闭 `BottomSheetDialog` / 弹窗：下滑跟手关闭、遮罩淡入淡出、键盘避让 | 原生 `BottomSheetBehavior` + 弹窗淡入缩放；返回键/点遮罩安全关闭不丢星图状态 | 原生减少动画退化 |
| `M06` | `btnTimePlay` / 视星等预设卡 | 提供仪器按键触感反馈 | 按下轻微缩放 `0.95 → 1.0`，视星等预设选中切换普鲁士蓝高亮 | `120ms` Decelerate；业务值即时写入不等待动画结束 | 即时切色无缩放 |
