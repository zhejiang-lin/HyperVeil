# HyperVeil

[![累计下载次数](https://img.shields.io/github/downloads/zhejiang-lin/HyperVeil/total?label=Downloads&color=green)](https://github.com/zhejiang-lin/HyperVeil/releases)
[![最新正式版](https://img.shields.io/github/v/release/zhejiang-lin/HyperVeil?label=Release)](https://github.com/zhejiang-lin/HyperVeil/releases/latest)
[![GitHub 星标数](https://img.shields.io/github/stars/zhejiang-lin/HyperVeil?style=flat&label=Stars&color=e6a700)](https://github.com/zhejiang-lin/HyperVeil)

HyperVeil 是一款适用于小米和 Redmi 手机的 LSPosed 模块。它可以隐藏桌面上的应用图标。隐藏后，应用仍保留在手机中，你可以在 HyperVeil 里打开应用，或随时将图标恢复到桌面。

[下载最新正式版](https://github.com/zhejiang-lin/HyperVeil/releases/latest) · [查看历史版本](https://github.com/zhejiang-lin/HyperVeil/releases) · [关注作者](https://github.com/zhejiang-lin)

> **隐藏图标不会给应用加锁。** 应用仍可能出现在系统设置、通知和最近任务中。如果需要限制他人打开应用，请另外设置应用锁。

## 界面预览

<p align="center">
  <a href="docs/preview/apps.png"><img src="docs/preview/apps.png" width="32%" alt="隐藏与恢复桌面图标"></a>
  <a href="docs/preview/modules.png"><img src="docs/preview/modules.png" width="32%" alt="查看 LSPosed 模块的启用状态"></a>
  <a href="docs/preview/about.png"><img src="docs/preview/about.png" width="32%" alt="检查版本更新并查看更新日志"></a>
</p>

点击图片可查看大图。图中的应用列表和模块状态均为演示数据。

## 安装前确认

- 手机运行 Android 13 或更高版本，使用小米系统桌面和小米手机管家。目前仅支持手机主用户。
- 手机已安装 LSPosed，且管理器首页显示「已激活」。LSPosed 是运行 HyperVeil 模块所需的框架，仅安装 HyperVeil 的 APK 无法启用隐藏功能。
- 如果只需要隐藏、打开和恢复图标，**无需单独给 HyperVeil 授予 Root 权限**。只有查看其他模块的启用状态时，才需要这项额外权限。

已在 Redmi Turbo 4 Pro（HyperOS 4、Android 17、LSPosed 2.2.3）上验证隐藏、打开和恢复功能。其他机型和系统版本的兼容性可能有所不同。

## 首次安装

1. **下载安装包。** 打开[最新正式版](https://github.com/zhejiang-lin/HyperVeil/releases/latest)，在页面下方的 **Assets**（附件）中选择以 `.apk` 结尾的文件。下载完成后，点击文件安装。
2. **启用模块。** 打开 LSPosed 管理器，进入「模块 → HyperVeil」，打开「启用模块」。
3. **选择作用域。** 作用域决定模块在哪个应用中运行。请只勾选 **「手机管家」**。部分系统将它显示为「安全服务」，可通过包名 `com.miui.securitycenter` 确认。无需勾选「系统桌面」或「系统框架」。
4. **让设置生效。** 重启手机，解锁后先打开一次手机管家，再打开 HyperVeil。
5. **检查连接。** 在「应用」页点击右上角的「刷新」。如果系统询问是否允许获取已安装的应用信息，可选「仅在使用中允许」。页面顶部显示 **「手机管家已连接」** 后，即可管理图标。

## 隐藏、打开和恢复图标

首次使用时，建议先选一个不常用的应用，按下表完成一次隐藏和恢复。

| 操作 | 在 HyperVeil 的「应用」页中 |
| --- | --- |
| 隐藏图标 | 搜索应用名称，点击「隐藏」并确认。返回桌面，检查图标是否已消失。 |
| 打开已隐藏的应用 | 选择「全部 → 只看已隐藏」，找到应用后点击「打开」。若系统询问是否允许启动，可选「本次允许」。 |
| 恢复图标 | 在已隐藏列表中点击「恢复」并确认，再返回桌面查看。 |
| 返回完整列表 | 点击「取消筛选」，清空搜索框，选择「全部」。 |

HyperVeil 与其他使用小米系统隐藏功能的工具共用一份名单。列表中可能包含你之前通过其他工具隐藏的应用，点击「恢复」也会让这些图标重新显示。

> **停用或卸载 HyperVeil 前，请先恢复需要显示的图标。** 卸载模块后，系统仍可能保留原来的隐藏设置。

## 应用分类与卸载

「应用」页分为「全部」「普通应用」「LSP 模块」和「系统应用」。分类下方的数字表示当前符合搜索和筛选条件的应用数量。

- **LSP 模块**指 LSPosed 模块。新安装的模块会自动归类，无需手动添加。没有桌面入口的模块显示「无图标」，如果模块提供独立设置页，可点击「设置」进入。
- **系统应用**包括系统组件和能识别出的预装应用，例如小米笔记、相册和计算器。为避免影响系统功能，这些应用的「卸载」按钮会置灰。

如果只想从桌面移除图标，请使用「隐藏」。点击「卸载」会打开系统卸载确认页，确认后会移除应用，并可能删除其本地数据。

### 查看 LSP 模块是否启用（可选）

这项功能默认关闭。如果使用 KernelSU 管理 Root 权限，可按以下步骤开启。

1. 打开 KernelSU，在「超级用户」中找到 HyperVeil，授予 Root 权限。
2. 返回 HyperVeil，进入「应用 → LSP 模块」，点击「读取状态 → 开启读取」。
3. 在 LSPosed 中更改模块开关后，返回 HyperVeil 或点击「刷新」查看结果。

「已启用」和「未启用」对应 LSPosed 中的开关。模块能否实际生效还取决于作用域和目标应用。若显示「状态未知」，表示未开启读取、权限不足或没有可核实的记录。

HyperVeil 只读查询模块包名和启用开关，不修改 LSPosed 配置。Root 授权适用于整个应用。如不再需要，请点击「关闭读取」，再到 KernelSU 撤销授权。

## 检查更新

在底部导航栏进入「关于」，点击「检查更新」或「重新检查」。页面会显示最新正式版、发布时间和更新日志。点击「打开 Release 页面」可前往 GitHub 下载新版 APK，直接覆盖安装。

HyperVeil 仅在手动检查时联网查询 GitHub，保留上次成功获取的发布信息，不会自动安装更新。应用列表、隐藏名单和模块配置均在本机处理，不会上传。

## 常见问题

### 「隐藏」按钮一直是灰色的，怎么办？

先查看「应用」页顶部的连接提示。如果显示「未收到手机管家回执」，依次检查以下几项。

1. 确认 LSPosed 已激活，HyperVeil 已启用。
2. 确认作用域是「手机管家」或「安全服务」（`com.miui.securitycenter`）。从早期版本升级的用户尤其需要检查这一项。
3. 打开一次手机管家，返回 HyperVeil 点击「刷新」。如果刚修改过作用域，请先重启手机。

如果只有个别模块显示「无图标」，说明它们没有可隐藏的桌面入口。**请勿清除系统桌面数据**，以免丢失桌面布局。

### 为什么找不到某个应用？

先切换到「全部」，取消「只看已隐藏」并清空搜索框。仍找不到时，请检查 HyperVeil 获取已安装应用信息的权限，再点击「刷新」。部分关键系统应用和没有桌面入口的普通后台组件不会列入可隐藏列表。

### 检查更新失败，还能下载新版吗？

可以。GitHub 暂时无法访问或限制请求次数时，可稍后重试，也可以直接打开[正式版下载页](https://github.com/zhejiang-lin/HyperVeil/releases/latest)。标有「上次检查」的信息来自本机缓存。

<details>
<summary>开发者说明（运行机制、日志与本地构建）</summary>

### 运行机制

模块要求框架支持 libxposed API 101。在手机管家主进程注册受签名权限保护的广播接收器，每次只更改用户确认的一个应用，通知桌面刷新后回读系统名单。小米私有接口可能随系统版本变化，接口与刷新通知的用法参考[米客的实现](https://github.com/MonwF/customiuizer/blob/421c16a0a6f2df759fb8078cfcb1dee456cbbe46/app/src/main/java/name/monwf/customiuizer/mods/Launcher.java#L1448-L1493)。

应用使用 `QUERY_ALL_PACKAGES` 识别没有桌面入口的模块，通过模块声明、设置入口及主 APK 和拆分 APK 中的入口文件分类。兼具模块和系统应用身份时优先列入「LSP 模块」，仍保留系统应用卸载保护。

### 诊断日志

在 LSPosed 日志中搜索 `HyperVeil` 和当前版本号，按编号检查执行进度。

| 编号 | 含义 |
| --- | --- |
| 00 | 进入模块 |
| 01 | 手机管家已就绪 |
| 02 | 接收器注册结果 |
| 03 | 收到应用请求 |
| 04 | 已返回隐藏名单或核对变更 |

### 本地构建

准备 JDK 17、Android SDK Platform 35、Build Tools 35.0.0，以及 Bash、curl、shasum、zip、unzip 和 openssl。将下方路径替换为本机 Android SDK 目录，在项目根目录运行以下命令。

```sh
export ANDROID_HOME=/path/to/android-sdk
bash test.sh
bash build.sh
```

- `test.sh` 只需 JDK，覆盖隐藏和恢复、应用分类、模块状态解析、版本比较及发布信息格式化。
- `build.sh` 从 Maven Central 下载并校验 libxposed API 101.0.1。生成的 APK 位于 `out/` 目录。编译用的小米接口声明和 Xposed API 不会打入安装包。
- 首次构建会在 `~/.android/hyperveil/` 生成本机签名文件。请妥善备份，不要上传到仓库。

</details>
