# HyperVeil

在小米系统桌面隐藏、打开和恢复应用图标。隐藏功能已在 Redmi Turbo 4 Pro（HyperOS 4、Android 17、LSPosed 2.2.3）上用专用测试应用验证隐藏、隐藏期间打开和恢复。

## 关于与更新

在底部导航栏点「关于」，可前往[作者主页](https://github.com/zhejiang-lin)关注作者、查看[项目仓库](https://github.com/zhejiang-lin/HyperVeil)和[历史版本](https://github.com/zhejiang-lin/HyperVeil/releases)。长按链接可复制地址。

点「检查更新」时应用通过 HTTPS 查询 GitHub 最新正式版，比对版本号并在本地保留上次成功获取的发布标题、时间和更新日志。打开「关于」可查看上次结果，点「重新检查」获取最新信息，点「打开 Release 页面」前往对应版本。不会后台检查、自动安装或上传应用列表、隐藏名单和模块配置。无法访问 GitHub 时可以稍后重试或手动查看发布页。

## 应用分类

点击「全部」「普通应用」「LSP 模块」「系统应用」切换列表。数字会随搜索和「只看已隐藏」更新。模块按 APK 入口、模块声明或模块设置入口识别，不代表模块已启用。预装应用更新后仍属于系统应用，兼具模块身份时优先列入 LSP 模块。

安装、更新、卸载应用或返回 HyperVeil 时自动重新分类。模块无需预先登记。应用使用 `QUERY_ALL_PACKAGES` 在本机识别无桌面入口的模块，检查主 APK 和拆分 APK 中的入口文件，列表不上传。无图标模块如果提供独立设置入口，可点「设置」。没有图标的普通后台组件和受保护的关键系统入口不列入可隐藏应用。

## 模块状态与卸载

在「LSP 模块」点「读取状态」，确认后使用 Root 只读查询 LSPosed 的模块包名和启用开关。该功能默认关闭。启用后返回应用或点「刷新」会重新读取。状态表示 LSPosed 中的开关，不保证已在目标进程生效。没有可核实记录、未授权或读取失败时显示「状态未知」。

KernelSU 授予整个应用 Root 权限。关闭读取后如不再使用，可在 KernelSU 撤销授权。分类、隐藏和卸载入口不依赖这项授权。仅支持兼容的 LSPosed 本地数据库格式。

普通应用和第三方模块的「卸载」会打开系统确认页。系统应用、更新过的系统组件和识别出的可移除预装应用均禁止从 HyperVeil 卸载。建议先恢复已隐藏的图标再卸载。

### 手机管家作用域

从 v0.1.4 起由手机管家（部分系统称为「安全服务」，包名 `com.miui.securitycenter`）处理系统隐藏名单。升级后检查 LSPosed 的作用域。此版本不再向系统桌面加载原生诊断库。

## 使用

1. 使用 Android 13 或更高版本的小米系统桌面和支持 libxposed API 101 的 LSPosed 环境。
2. 安装 APK。在 LSPosed 的「模块」里启用 HyperVeil，作用域只勾选「手机管家」（`com.miui.securitycenter`）。重启手机管家进程或重启手机后，先打开一次手机管家。
3. 打开 HyperVeil，点「刷新」。看到「手机管家已连接」后，搜索应用名称或包名，点「隐藏」并确认。
4. 回桌面检查图标。在 HyperVeil 点「只看已隐藏」，可以「打开」或「恢复」。如果系统弹出启动确认，可选择「本次允许」。

仅支持主用户。使用小米系统的隐藏名单，其他工具隐藏的应用也可能出现在列表里。恢复会修改同一份名单。**停用或卸载模块前，先恢复需要显示的图标。** 隐藏图标不提供访问控制，应用仍可能出现在设置、通知和最近任务中。

## 实现与排查

模块在手机管家主进程注册需要签名权限的接收器。每次只更改用户确认的一个包，通知桌面刷新并回读系统名单。名单更新后仍需检查桌面显示。未连接时禁用修改按钮。

小米私有接口随系统版本可能变化。接口与刷新通知的用法参考 [米客 Launcher.setupLauncher](https://github.com/MonwF/customiuizer/blob/421c16a0a6f2df759fb8078cfcb1dee456cbbe46/app/src/main/java/name/monwf/customiuizer/mods/Launcher.java#L1448-L1493)。

在 LSPosed 模块日志里搜索 `HyperVeil 0.1.7`。00 表示模块入口，01 表示手机管家就绪，02 表示接收器注册，03 表示收到请求，04 表示已返回名单或核对变更。请勿清除系统桌面数据。

## 本地构建

需要 JDK 17、Android SDK Platform 35、Build Tools 35.0.0、Bash、curl、shasum、zip、unzip 和 openssl。构建脚本从 Maven Central 下载并校验 libxposed API 101.0.1。

```sh
export ANDROID_HOME=/path/to/android-sdk
bash test.sh
bash build.sh
```

安装包生成在 `out/HyperVeil-0.1.7.apk`。首次构建在 `~/.android/hyperveil/` 生成本机签名，请妥善备份，不要上传。编译用的小米接口声明和 Xposed API 不打入 APK。

`test.sh` 只依赖 JDK，使用模拟服务检查读取、隐藏、重复操作、恢复、受保护应用和写入未生效的情况。
