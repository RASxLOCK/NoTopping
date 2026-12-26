# 不许起飞! / NoTopping!

适配 **澎湃 OS 3 / HyperOS 3及以上** 的 LSPosed 模块，用来控制“点击状态栏回到顶部”。

本工程使用 **libxposed API 101（legacy API）**，面向 LSPosed **2.0.1（7639）/ API 101** 及更新版本。它**不是** API 102 模块，也不是旧式 XposedBridge 82/93 模块。

- 包名：`ras.notopping.lock`
- 应用名：不许起飞!（English: NoTopping!）
- 版本：1.0.4
- 作者：[@RASxLOCK](https://github.com/RASxLOCK)
- 最低 Android：8.0（API 26）
- 适配框架：LSPosed API 101

> LSPosed 从 v2.0.1 开始完整支持 libxposed API 101；API 102 是 v2.1.0 才加入的。因此这个包匹配 2.0.1（7639）。

## 功能

只有一个设置项，两个互斥模式：

| 模式 | 存储值 | 行为 |
| --- | --- | --- |
| 完全禁用 | `0` | 单击、双击状态栏都不回到顶部 |
| 单击改为双击 | `1` | 单击不触发；只有双击才回到顶部 |

默认是“单击改为双击”。在应用内切换后会立即写入 LSPosed 远程配置，Hook 每次调用都会重新读取，因此不需要重启系统界面。

界面使用 **Miuix 0.9.3**，模式选择使用 `RadioButtonPreference`，不是两个独立开关，避免出现两个模式同时选中或同时关闭的状态。状态卡用“已激活 / 未激活”表示状态：已激活显示绿色勾，未激活显示红色叉；已激活时卡片副标题显示宿主 LSPosed 的版本（例如 `LSPosed 2.0.1 (7639)`），切换模式时会触发一次开关触觉反馈。大标题与状态卡之间留有更大的间距。选中的选项标题和注释都变为强调色，勾选标记在右侧，标题与注释左对齐。顶部使用本地化应用名作为居左的大标题，应用界面会自动切换中英文。页面底部显示可点击的 GitHub 图标和作者 `@RASxLOCK`。

应用图标使用需求中的图 2，源图保留在 `art/icon-source.jpg`。

## 原理

参考 [nismison/FuckScrollTop](https://github.com/nismison/FuckScrollTop) 的实现，只 Hook SystemUI 的唯一出口：

```text
com.miui.systemui.statusbar.StatusBarClickTool
    #invokeInputManager(boolean isDoubleTap)
```

SystemUI 的调用链：

```text
PhoneStatusBarView.onTouchEvent
  -> StatusBarLongPressGestureDetector.onSingleTapConfirmed / onDoubleTapEvent
    -> StatusBarClickTool.invokeInputManager(boolean isDoubleTap)
      -> MiuiInputManager.scrollToTop()
```

`invokeInputManager` 的参数就是“是否双击”：

- “完全禁用”：无论参数是 `false` 还是 `true` 都直接返回 `null`，吞掉回顶动作。
- “单击改为双击”：参数为 `false`（单击）时吞掉；参数为 `true`（双击）时调用 `chain.proceed()` 放行。

如果目标类或方法不存在，Hook 安装失败并不影响系统运行，日志会记录 `Hook install failed`。这个 Hook 点属于 MIUI/HyperOS SystemUI 私有实现，系统更新后理论上可能改名或改签名。

另一份参考 [xiaoyvyv/fuck-hyperos-scroll-top](https://github.com/xiaoyvyv/fuck-hyperos-scroll-top) 也使用了 libxposed API 101，但它的做法是 Hook `MiuiInputManager.scrollToTop()` 来整体禁用；本模块保留“单击改双击”，所以使用上面的布尔参数出口。

## 使用

> `1.0.4` 起包名改为 `ras.notopping.lock`。旧版 `com.fuckscrolltop.legacy` 不能覆盖升级，请先禁用并卸载旧模块，再安装这一版。旧配置不会迁移，模式需重新选择。

1. 如果已安装旧版，请先在 LSPosed 中禁用并卸载旧包（`com.fuckscrolltop.legacy`）。
2. 从 GitHub Releases 下载并安装 APK（系统要求 Android 8.0 以上）：
   ```bash
   adb install -r NoTopping-v1.0.4-api101.apk
   ```
3. 打开 LSPosed，进入“模块”，启用 **不许起飞!**（英文系统为 **NoTopping!**）。
4. 作用域勾选 **系统界面（`com.android.systemui`）**。`module.prop` 里声明了 `staticScope=true`，通常已经固定为这个作用域。
5. 重启系统界面或重启设备，让 Hook 首次生效。
6. 打开“不许起飞!”，确认状态卡显示“已激活”，再选择模式。

首次启用或模块升级后都需要重启 SystemUI；之后切换模式会实时生效。

### 判断是否生效

- 状态栏单击：选择“完全禁用”或“单击改为双击”后都不应再回到顶部。
- 状态栏双击：选择“完全禁用”不应回顶；选择“单击改为双击”应回顶。
- LSPosed 日志中过滤标签 `FuckScrollTopLegacy`，启用成功会看到：
  - `Hook installed: com.miui.systemui.statusbar.StatusBarClickTool#invokeInputManager(boolean)`
  - 拦截时出现 `Blocked scroll-to-top ...`

如果状态卡一直显示“未激活”，请确认模块已经启用、作用域包含系统界面，然后重新打开应用或重启系统界面。

## 构建

环境：

- JDK 17
- Android SDK Platform 37.0（`platforms;android-37.0`）和 Build-Tools 36.0.0 或 37.0.0
- Gradle 9.3.1、AGP 9.1.1、Kotlin 2.4.0
- Miuix 0.9.3 的 AAR 要求 `minCompileSdk=37`，所以这里必须用 compileSdk 37；`targetSdk` 保持 35。
- 使用 AGP 9 的内置 Kotlin 支持，不再应用 `org.jetbrains.kotlin.android`。Compose 编译器插件声明为 2.4.0，Gradle 会据此把 KGP 对齐到 2.4.0。

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/Android/Sdk
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

产物在 `app/build/outputs/apk/release/app-release.apk`。

### arm64 Linux 主机

AGP 从 Maven 下载的 Linux AAPT2 是 x86_64 可执行文件。在 arm64 Linux 或手机 proot 内构建时，直接执行会报 `AAPT2 ... Syntax error` 或“Daemon startup failed”。可以安装 `qemu-user-static` 以及 x86_64 的 `libc6`、`libgcc-s1`，再用一个名为 `aapt2` 的包装脚本执行它，并通过 Gradle 属性覆盖：

```properties
android.aapt2FromMavenOverride=/path/to/aapt2
```

普通的 x86_64 电脑不需要这一步。

```sh
#!/bin/sh
exec /usr/bin/qemu-x86_64-static -L / /path/to/aapt2-x86_64 "$@"
```

没有 `local.properties` 时，在工程根目录创建：

```properties
sdk.dir=/path/to/Android/Sdk
```

单元测试覆盖了两个模式的决策矩阵。

### 签名

公开仓库不包含发布签名私钥。正式 APK 由作者在本地使用单独保存的密钥签名；源码仓库里只提供模板 `keystore.properties.example`。

- 需要自行构建 release 时，复制 `keystore.properties.example` 为 `keystore.properties`，填入自己的密钥路径和密码。
- 如果没有 `keystore.properties`，Gradle 会回退到 debug 签名，仍然可以构建并安装，但生成的 APK 不能覆盖官方发布包。
- 不要把真实的 `keystore/`、`keystore.properties`、`*.jks`、`*.p12` 提交到仓库。`.gitignore` 已经默认忽略这些文件。

## 目录结构

```text
app/src/main/
├── java/ras/notopping/lock/
│   ├── App.kt                 # 连接 LSPosed service
│   ├── ScrollTopConfig.kt     # 模式常量与拦截策略
│   ├── hook/HookEntry.kt      # API 101 的 XposedModule 入口
│   └── ui/MainActivity.kt     # Miuix 设置界面
├── resources/META-INF/xposed/
│   ├── java_init.list
│   ├── module.prop
│   └── scope.list
└── res/                       # 图标、主题、中英文文案（values / values-en）
```

LSPosed API 约定：

- `io.github.libxposed:api:101.0.1` 必须 `compileOnly`，由框架在目标进程提供。
- `io.github.libxposed:service:101.0.0` 必须打包进 APK，设置界面通过它连接远程配置。
- `module.prop` 里 `minApiVersion=101`、`targetApiVersion=101`、`staticScope=true`。
- 入口类写在 `META-INF/xposed/java_init.list`，不是旧式 Xposed 的 `assets/xposed_init`。

## 兼容性说明

- 目标方法基于公开参考模块在 HyperOS 3 的 SystemUI 上使用的实现；本工程已通过编译、单元测试和 APK 静态检查，但未在目标手机上做运行验证。
- 如果系统界面更新导致 `StatusBarClickTool` 改名，需要在 `HookEntry.kt` 中调整目标类。
- 不要和其他的状态栏回顶模块同时启用，否则多个 Hook 会互相覆盖。
- 模块只声明 `com.android.systemui` 作用域，不会修改其他应用。
- 模块自 1.0.4 起使用包名 `ras.notopping.lock`，与旧版 `com.fuckscrolltop.legacy` 是两个独立应用，不能互相覆盖升级，LSPosed 配置也不会迁移。

## 参考

- [nismison/FuckScrollTop](https://github.com/nismison/FuckScrollTop)
- [xiaoyvyv/fuck-hyperos-scroll-top](https://github.com/xiaoyvyv/fuck-hyperos-scroll-top)
- [LSPosed changelog](https://github.com/LSPosed/LSPosed/blob/master/CHANGELOG.md)（v2.0.1 完整支持 API 101；v2.1.0 实现 API 102）

## License

MIT，见 [LICENSE](LICENSE)。
