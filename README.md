# HyperVeil

在小米系统桌面隐藏、打开和恢复应用图标。v0.1.3 为实验版，面向 Redmi Turbo 4 Pro，尚待真机验证。

### v0.1.3 原生入口诊断

arm64 测试包同时保留 Java 入口和 LSPosed 原生入口。原生库只向本地连接返回版本号，应用核对桌面 UID。原生连接成功仅表示库已加载并可通信，不能证明隐藏名单可用。当前隐藏与恢复仍依赖 Java 接收器，纯原生桌面暂未实现名单读写。原生诊断日志可用 `logcat -d -s HyperVeilNative:I` 查看。入口格式参考 [WOMMO](https://github.com/YifePlayte/WOMMO) 和 [NativeHookKit](https://github.com/YifePlayte/NativeHookKit)。

## 使用

1. 使用 Android 13 或更高版本的小米系统桌面和支持 libxposed API 101 的 LSPosed 环境。
2. 安装 APK。在 LSPosed 的「模块」里启用 HyperVeil，作用域只勾选「系统桌面」（`com.miui.home`）。重新启动桌面进程或重启手机。
3. 打开 HyperVeil，点「刷新」。看到「系统桌面已连接」后，搜索应用名称或包名，点「隐藏」并确认。
4. 回桌面检查图标。在 HyperVeil 点「只看已隐藏」，可以「打开」或「恢复」。

仅支持主用户。使用小米系统的隐藏名单，其他工具隐藏的应用也可能出现在列表里。恢复会修改同一份名单。**停用或卸载模块前，先恢复需要显示的图标。** 隐藏图标不提供访问控制，应用仍可能出现在设置、通知和最近任务中。

## 实现与排查

模块在系统桌面注册需要签名权限的接收器。每次只更改用户确认的一个包，通知桌面刷新并回读系统名单。名单更新后仍需检查桌面显示。未连接时禁用修改按钮。

小米私有接口随系统版本可能变化。接口与刷新通知的用法参考 [米客 Launcher.setupLauncher](https://github.com/MonwF/customiuizer/blob/421c16a0a6f2df759fb8078cfcb1dee456cbbe46/app/src/main/java/name/monwf/customiuizer/mods/Launcher.java#L1448-L1493)。

在 LSPosed 模块日志里搜索 `HyperVeil 0.1.3`。00 表示模块入口，01 表示桌面包就绪，02 表示接收器注册，03 表示收到请求，04 表示已返回名单或核对变更。请勿清除系统桌面数据。

## 本地构建

需要 Android NDK r27d、JDK 17、Android SDK Platform 35、Build Tools 35.0.0、Bash、curl、shasum、zip、unzip 和 openssl。构建脚本从 Maven Central 下载并校验 libxposed API 101.0.1。

```sh
export ANDROID_NDK_HOME=/path/to/android-ndk-r27d
export ANDROID_HOME=/path/to/android-sdk
bash test.sh
bash build.sh
```

安装包生成在 `out/HyperVeil-0.1.3.apk`。首次构建在 `~/.android/hyperveil/` 生成本机签名，请妥善备份，不要上传。编译用的小米接口声明和 Xposed API 不打入 APK。

`test.sh` 只依赖 JDK，使用模拟服务检查读取、隐藏、重复操作、恢复、受保护应用和写入未生效的情况。
