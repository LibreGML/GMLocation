# GMLocation

> 影梭（VirtGO）的 Material Design 3 重制版：更清爽的界面、更顺手的位置模拟。

GMLocation 是一个 Android 位置模拟（Fake GPS）应用，**Fork 自开源的「影梭」项目**，并用 **现代 Material Design 3** 重做了整套界面：雾蓝配色、玻璃质感卡片、一体化主页、圆形悬浮摇杆，完整适配 Android 17 的边到边与刘海屏。

| 主页与悬浮摇杆 | 地点搜索 | 设置 |
| :---: | :---: | :---: |
| <img src="images/screen-home.jpg" width="230" alt="主页与悬浮摇杆" /> | <img src="images/screen-search.jpg" width="230" alt="地点搜索" /> | <img src="images/screen-settings.jpg" width="230" alt="设置" /> |

> 左：一体化主页，地图铺满全屏，圆形悬浮摇杆可拖动，右下角 FAB 一键开始 / 停止模拟。中：输入关键词后弹出的地点结果面板，深玻璃半透明，不遮挡右侧控件。右：设置页，卡片分组，可调速度、海拔、偏移、隐藏摇杆与日志。

## 1. 功能

- **地图选点**：点击地图放下定位针，长按可反查地址
- **位置搜索**：输入地点或坐标，按回车后弹出地点结果；点地图其他位置即收起
- **坐标输入**：直接输入经纬度，落到对应位置
- **模拟控制**：FAB 一键开始 / 停止；模拟中重新选点会直接传送到新位置
- **悬浮摇杆**：圆形摇杆，步行 / 跑步 / 驾车三档速度，可在模拟时连续移动；设置里可关闭
- **历史记录**：保存模拟过的位置与搜索记录，支持搜索、单条删除与全部清空
- **设置项**：三档速度、海拔、随机偏移、偏移上限、历史有效期、隐藏悬浮摇杆、打开日志
- **应用内升级**：设置页点击「版本号」即可检查 GitHub Release，发现新版后直接下载并拉起安装器
- **权限**：首次启动直达主页并自动申请定位权限

## 2. 界面

界面是本次重制的重点，全部采用 Material Design 3：

- 一体化主页：没有抽屉、没有欢迎页和协议页，打开即见地图
- 雾蓝色板：浅色与深色两套主题，主色、卡片、文字层级统一
- 玻璃卡片：搜索胶囊、提示条、搜索结果面板都使用半透明玻璃与圆角
- 轻提示：提示条固定贴在右下角 FAB 正上方 5dp，自动淡出，不遮挡操作
- 边到边与刘海：状态栏、刘海、手势导航条全部避让，地图仍然铺满

## 3. 与影梭的关系

GMLocation **Fork 自 [影梭（GoGoGo / VirtGO）](https://github.com/ZCShou/GoGoGo)**。位置模拟的核心能力来自影梭，本项目的改动主要集中在上层界面与交互：

- 依赖升级到当前最新稳定版（AGP 9.5.3、Gradle 9.9.3、compileSdk 37）
- 合并 Fragments 与抽屉栏，重写为一体化主页
- 重做全部页面、控件、图标与动画
- 删除开发人员选项、检测更新、问题反馈、联系作者等页面
- 新增应用内检查更新与升级

包名沿用 `mo.lin.location`。

## 4. 构建

环境要求：

- JDK 21
- Android SDK：compileSdk / targetSdk 37，minSdk 27
- Gradle Wrapper 9.9.3、Android Gradle Plugin 9.5.3

百度地图与定位 SDK 的 AK 放在 `local.properties`（不提交到仓库）：

```properties
sdk.dir=/path/to/android-sdk
MAPS_API_KEY=你的百度地图 AK
MAPS_SAFE_CODE=你的安全码
```

构建 Debug 包：

```bash
./gradlew :app:assembleDebug
```

产物位于 `app/build/outputs/apk/debug/`；Release 包用 `:app:assembleRelease`，产物位于 `app/build/outputs/apk/release/`。

## 5. 版本

当前版本：**2.0.1**（`versionCode 2001`）。界面为 Material Design 3 重制版。

## 6. 许可

本项目使用 [GNU General Public License v3.0](LICENSE) 许可。

由于 Fork 自 GPL-3.0 的影梭项目，GMLocation 同样以 GPL-3.0 发布，并保留对原项目的署名与链接。

## 7. 免责声明

本项目仅供学习与测试使用，请勿用于侵犯他人隐私、欺诈或其他违法用途。使用本应用产生的一切后果由使用者自行承担。
