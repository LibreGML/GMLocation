# GMLocation 总体计划：依赖现代化 + md3 雾蓝 UI 重构

> 说明：`lxsfful/dsh-go` **只是 UI/UX 风格参考**，与本项目没有上下游关系。我们只借用它的**视觉语言**（雾蓝配色、玻璃质感、圆角层级、字号节奏、动效曲线）与交互质感，不移植它的任何业务代码，也不替换本项目的构建与包结构。

---

## 第一部分 · 依赖现代化（先做，做到构建通过）

### 1.1 现状盘点（改前）

| 项 | 当前 | 目标（实测最新稳定） |
| --- | --- | --- |
| Gradle wrapper | 8.13 | **9.9.3**（services.gradle.org current） |
| AGP | 8.12.1 | **9.5.3**（Google Maven 最新稳定，其后为 9.6.0-alphaXX） |
| compileSdk | 32 | **37**（本地已装 `android-37.0`，API 37） |
| targetSdk | 32 | **37** |
| buildToolsVersion | 36.0.0 | **37.0.0**（本地已装） |
| material | 1.7.0 | **1.14.0** |
| appcompat | 1.5.1 | **1.8.0** |
| constraintlayout | 2.1.4 | **2.2.2** |
| preference | 1.2.1 | 1.2.1（已是最新稳定，1.3.0 仍是 alpha） |
| lifecycle-viewmodel-ktx | 2.5.1 | **2.11.1** |
| okhttp | 4.12.0 | **5.5.1** |
| xlog | 1.11.1 | 1.11.1（已最新） |
| markwon core | 4.6.2 | 4.6.2（已最新） |
| junit | 4.13.2 | 4.13.2（已最新） |
| androidx.test.ext:junit | 1.3.0 | 1.3.0（已最新） |
| androidx.test:runner | 1.7.0 | 1.7.0（已最新） |
| espresso-core | 3.7.0 | 3.7.0（已最新） |
| secrets-gradle-plugin | 2.0.1 | 2.0.1（Maven Central / Plugin Portal 均无更新版本） |
| minSdk | 27 | **保持 27**（提高会砍掉设备兼容，且新依赖均支持 27） |

已确认的构建环境：JDK 21.0.13、CLASH 代理 `127.0.0.1:7897` 可用、`~/.gradle` 缓存中有 material 1.14.0 等产物。

### 1.2 为适配 AGP 9 必须改的构建脚本（已改）

- `build.gradle`：`classpath 'com.android.tools.build:gradle:9.5.3'`。
- `app/build.gradle`：
  - `compileSdk = 37`、`buildToolsVersion = '37.0.0'`、`targetSdk = 37`；
  - `minSdkVersion 27 / targetSdkVersion 32` → 属性赋值 `minSdk = 27 / targetSdk = 37`（AGP 9 移除方法式写法）；
  - `packagingOptions` → `packaging`（AGP 9 移除了旧名）；
  - 旧 `applicationVariants.configureEach { output.outputFile ... }` → **`androidComponents.onVariants { variant -> variant.outputs.each { output.outputFileName.set(...) } }`**（AGP 9 移除旧 Variant API）；
  - `ndkVersion` 由 `26.2.11394342` 改为 `27.0.12077973`（与 AGP 9 默认 NDK 对齐，若本机无此版本将由 SDK Manager 自动补装）。
- `gradle.properties`：删除 AGP 9 已移除/默认项（`android.useAndroidX`、`android.enableJetifier`、`android.nonFinalResIds`、`android.nonTransitiveRClass`、`org.gradle.unsafe.configuration-cache`——后者在 Gradle 9 已改名且与 secrets 插件不兼容），内存上调为 `-Xmx4g`。

### 1.3 预计的代码级破坏点与处理原则

| 依赖 | 破坏点 | 处理 |
| --- | --- | --- |
| okhttp 4.12 → 5.5.1 | Kotlin 化：`MediaType.parse()`、`Response.body()` 空安全、`RequestBody.create` 签名 | 改用 `toMediaType()` 等新 API；`Response.body` 判空改为非空处理 |
| AGP 9 | 旧 Variant API、`packagingOptions`、`minSdkVersion()` 全部移除 | 已按 §1.2 改造；如仍报错，改到 `androidComponents` 对应扩展点 |
| material 1.14 | 部分旧控件/属性移除、主题属性收紧 | 按编译器报错逐项替换为 md3 等价控件（本就要做 UI 重构，天然消化） |
| appcompat 1.8 | 少量 API 提升到 androidx.core | 按报错替换 |
| compileSdk/targetSdk 37 | 强制 edge-to-edge、前台服务类型、预测性返回 | 与 UI 重构合并处理（§2.4） |

**红线**：不使用"降回旧版本"或"注释掉代码"来消除错误。每改一处即构建验证，直到 `:app:assembleDebug` 与 `:app:assembleRelease` 均 BUILD SUCCESSFUL。

---

## 第二部分 · UI/UX 重构（在依赖升级通过之后做）

### 2.1 视觉基线：雾蓝主题（取自 dsh-go `site/share/viewer.css`）

该文件头注释写明 "Colours follow the app's default theme (雾蓝), light and dark"，据此建立唯一色板（浅色 / 深色）：

| token | 浅色 | 深色 |
| --- | --- | --- |
| bgTop | #EBF1FE | #1D222C |
| bgBottom | #F6F7FC | #1B1C23 |
| ink | #1E232E | #E6E9F0 |
| ink2 | #4F5562 | #B6BBC5 |
| ink3 | #646974 | #9A9EA9 |
| ink4 | #A1A5AC | #656971 |
| line | rgba(11,21,45,.08) | rgba(255,255,255,.09) |
| glass | rgba(255,255,255,.78) | rgba(43,48,60,.82) |
| card | rgba(255,255,255,.62) | rgba(255,255,255,.05) |
| solid | #FBFCFF | #232730 |
| bubble/container | #D9E4FD | #293144 |
| primary | #4B67B4 | #97B1F0 |
| onPrimary | #FFFFFF | #121C34 |
| danger | #A54743 | #E69089 |
| success | #337250 | #8BCCA6 |
| warning | #936123 | #E6BD7C |
| 阴影 | `0 8px 24px rgba(11,21,45,.08), 0 1px 3px rgba(11,21,45,.05)` | `0 8px 24px rgba(0,0,0,.35), 0 1px 3px rgba(0,0,0,.25)` |

风格要素（从参考站点提炼）：玻璃层 + 0.5dp 描边 + 18px 模糊 + `saturate(1.3)`；圆角梯度 8/12/16/24/28/999dp；胶囊化控件；`dv-in` 那种 8px 上浮淡入（0.24s ease-out）；远山蓝般的低饱和主色。

### 2.2 控件现代化

全部界面替换为 Material 3 控件：`MaterialToolbar`、`MaterialCardView`（玻璃卡）、`MaterialButton`（filled/tonal/icon-only）、`MaterialButtonToggleGroup`（地图类型）、`TextInputLayout`（搜索、坐标、数值）、`MaterialSwitch`、`BottomSheetDialogFragment`（坐标输入/数值编辑）、`MaterialAlertDialogBuilder`、`Snackbar`（锚定底部控制卡）、`RecyclerView` 替代 `ListView`+`SimpleAdapter`。

### 2.3 一体化主页（核心）

抛弃 `DrawerLayout + NavigationView + Fragment` 的抽屉结构，改为「地图铺满 + 玻璃悬浮层」：

1. 底层 `MapView` 全屏铺满（edge-to-edge，无 `fitsSystemWindows`）。
2. 顶部玻璃胶囊：应用标题 `GMLocation` + 搜索输入 + 两个小图标按钮（**历史记录**、**设置**）——这就是原抽屉两个入口的新去处。
3. 右侧控件列：回到当前位置、放大、缩小、输入坐标、普通/卫星切换。
4. 底部玻璃控制卡：状态点 + 状态文案 + 坐标/速度信息 + 主操作按钮（开始/停止模拟）。
5. 搜索以浮层展开，结果用玻璃卡列表（POI 建议 + 搜索历史），300ms 防抖沿用现有逻辑。

删除：`activity_main.xml`/`main_content.xml`/`main_map.xml` 旧结构、`nav_header.xml`、`menu_nav.xml`、`menu_main.xml`、`Toolbar` 顶部条。

### 2.4 Android 17 / 边到边 / 刘海适配

- `EdgeToEdge.enable()` 统一在 `BaseActivity`；`WindowInsetsCompat` 为顶部胶囊与底部控制卡分别加 statusBars+navigationBars+displayCutout 内边距；地图始终铺满底层。
- `layoutInDisplayCutoutMode = always`（API 30+ 守卫）。
- 返回键改 `OnBackPressedDispatcher`（预测性返回）。
- 前台服务通知改用 md3 渠道与图标（`GMLocation` 品牌）。

### 2.5 子页面同步改造

- 历史记录：`MaterialToolbar` + `RecyclerView` 玻璃卡列表 + 空态卡；删除原 `ListView/SimpleAdapter`。
- 设置：md3 卡片分组（移动/位置偏移/记录/关于），`MaterialSwitch`、`MaterialButtonToggleGroup`，数值行用 `BottomSheet` 弹出输入；**删除"开发人员选项"入口、「检测更新」「问题反馈」「联系作者」三项及其页面、代码、资源**。
- 悬浮摇杆：圆形/按键两种样式改为雾蓝配色与玻璃底，交互反馈加按压缩放。

### 2.6 首启流程与图标

- **删除欢迎页**（`WelcomeActivity`、`activity_welcome.xml`、`welcome.webp`），删除用户协议与隐私政策（两个 layout 及文案）。首次启动直达一体化主页，随后自动弹出权限申请（定位、通知），走系统流程。
- 应用名统一为 **GMLocation**（桌面标签、任务栈、通知、关于页）；包名维持已确认的 `mo.lin.location` 不改。
- 图标改为**代码绘制**的自适应图标：雾蓝渐变底 + 白色定位针 + 梭形弧，含 `monochrome` 单色层，并用脚本生成各密度 PNG 与 512×512 商店图。

### 2.7 交互质感

统一动效曲线（`PathInterpolator(0.2,0,0,1)` 为主）、入场 260ms 上浮淡入、按压 96ms 缩放到 0.94、状态切换交叉淡变 220ms、列表 `DefaultItemAnimator` 200ms、搜索浮层 200ms 展开；全部尊重系统"减少动态效果"。

---

## 第三部分 · 执行顺序与验收

### 3.1 顺序（每步都构建验证）

1. **依赖升级** → 构建通过（第一部分）。
2. **主题与色板** → 新建 `values/colors.xml`（`gm_*`）、`values-night/colors.xml`、`themes.xml`、`dimens.xml`、动效资源；旧颜色/样式清理。
3. **清理** → 删除四个功能（开发人员选项/检测更新/问题反馈/联系作者）、欢迎页、协议页及其代码资源。
4. **一体化主页** → 新布局与 `MainActivity` 绑定重写（功能逻辑保留：定位、搜索、选点、模拟启停、摇杆）。
5. **子页面** → 历史页、设置页、坐标输入、POI 信息窗、悬浮摇杆。
6. **图标与适配** → 自适应图标与 PNG、edge-to-edge/刘海/返回键收尾。

### 3.2 验收标准

- `./gradlew :app:assembleDebug` 与 `:app:assembleRelease` 均成功。
- 装到 `192.168.0.166:42811`，冷启动**直达一体化主页**，并**自动弹出权限申请**；授权后地图渲染正常。
- 地图选点、搜索、坐标输入、开始/停止模拟、历史记录、设置项均可用（不因 UI 重构破坏功能）。
- 全仓库不再残留四个被删功能的代码/资源/字符串/菜单项。
- 配色与 dsh-go 雾蓝色板逐项一致，浅色/深色都验证。
- 名称与图标全部为 GMLocation。
- 保留项：`mo.lin.location` 包名、百度地图/定位/搜索能力、摇杆功能、历史记录与设置。

### 3.3 已知风险

- AGP 9 与 secrets 插件 2.0.1 的兼容性；若不兼容，则用一小段 Gradle 脚本直接读 `local.properties` 注入 `buildConfigField`/`manifestPlaceholders`（属实现替换，不是版本回退）。
- 16 KB 页对齐：`libindoor.so` 为 0x1000，需排除该库并真机回归；若地图异常则恢复并记为已知限制。
- targetSdk 37 的运行时行为（前台服务、通知）需真机验证。
