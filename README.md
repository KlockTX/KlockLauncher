<div align="center">

<img src="HMCL/image/klocklauncher.png" width="112" alt="KlockLauncher">

# KlockLauncher

**跨平台 Minecraft 启动器 · Klock 蓝紫设计 · 开源**

[![Release](https://img.shields.io/github/v/release/KlockTX/KlockLauncher?style=flat-square)](https://github.com/KlockTX/KlockLauncher/releases)
[![License](https://img.shields.io/github/license/KlockTX/KlockLauncher?style=flat-square)](https://github.com/KlockTX/KlockLauncher/blob/main/LICENSE)
[![Issues](https://img.shields.io/github/issues/KlockTX/KlockLauncher?style=flat-square)](https://github.com/KlockTX/KlockLauncher/issues)
[![Stars](https://img.shields.io/github/stars/KlockTX/KlockLauncher?style=flat-square)](https://github.com/KlockTX/KlockLauncher/stargazers)

[下载](#下载) · [功能](#功能) · [构建](#构建) · [贡献](#参与贡献) · [许可证](#许可证)

</div>

KlockLauncher（KL）是基于 [HMCL](https://github.com/HMCL-dev/HMCL) 的社区增强发行版。它保留 HMCL 的跨平台能力、版本安装、Java 管理、加载器与整合包支持，并重做了桌面视觉与皮肤库，补齐任务中心、前置依赖、崩溃急救和本地音乐播放等体验。

> 本项目不是 HMCL 官方发行版，与 HMCL 团队、Mojang 或 Microsoft 均无隶属关系。

## 下载

当前公开版本：**v0.1.0**

| 产物 | 适合场景 |
| --- | --- |
| [Windows 安装包](https://github.com/KlockTX/KlockLauncher/releases/download/v0.1.0/KlockLauncher-0.1.0-setup.exe) | 推荐 Windows 用户，按用户安装并创建快捷方式 |
| [便携包](https://github.com/KlockTX/KlockLauncher/releases/download/v0.1.0/KlockLauncher-0.1.0-portable.zip) | 免安装，包含 exe/sh/jar |
| [JAR](https://github.com/KlockTX/KlockLauncher/releases/download/v0.1.0/KlockLauncher-0.1.0.jar) | 已有 Java 环境，跨平台运行 |
| [全部 Release](https://github.com/KlockTX/KlockLauncher/releases/tag/v0.1.0) | 查看 deb、exe、校验和与版本说明 |

运行要求：**Java 17 或更高版本**。

## 功能

### 启动器

- Windows / Linux / macOS
- 版本安装、Java 检测与管理
- Forge / Fabric / NeoForge / Quilt
- 整合包导入、导出与安装
- 实例隔离、Mod / 资源包 / 光影 / 世界 / 截图 / 服务器管理
- Microsoft / 离线 / Authlib 账户
- 任务中心与统一后台任务视图

### Klock 体验

- 固定浅色主题与蓝紫主色，不跟随 Monet
- 统一侧栏、卡片、搜索框、按钮与 12px 圆角
- 首次引导：语言、游戏目录、Java 运行时
- 页面切换动画与响应式布局

### 皮肤库

- LittleSkin 公共皮肤/披风浏览
- 搜索、最新/最多点赞排序、Steve/Alex 模型筛选
- 3D 预览、下载、应用
- 我的皮肤：本地导入、筛选、删除、默认皮肤、拖拽排序
- 玩家名/UUID 查询
- Classic/Alex 模型选择与替换纹理

### 稳定性

- Mod 依赖解析：必需/可选/内置分组
- 「安装全部必需前置」一键队列
- 已安装检测、缺失确认、递归依赖、游戏版本/加载器匹配
- 崩溃原因分析、日志导出、帮助文档入口、实例管理入口
- 下载源测速与自动选择较快源

### 其他

- 本地音乐播放器（WAV/AIFF）
- Windows exe 图标补丁、安装包、便携包与 SHA 校验

## 界面

默认采用 Klock 浅色扁平主题：

- 主色：Klock 蓝紫
- 卡片：白色、12px 圆角、无硬边框
- 侧栏：通栏分组线、浅紫选中态
- 图标：原创六边形粗线时钟，三条指针相隔 120°

图标源文件：[klocklauncher.svg](HMCL/image/klocklauncher.svg)

## 构建

### 环境

- JDK 17+（推荐 JDK 25）
- Windows 安装包需要 [Inno Setup 6](https://jrsoftware.org/isinfo.php)

### 构建产物

```shell
./gradlew clean build
```

输出位于 `HMCL/build/libs`：

- `KlockLauncher-<version>.jar`
- `.exe`
- `.sh`
- `.deb`
- `KlockLauncher-<version>-portable.zip`
- SHA-1 / SHA-256 / SHA-512 校验文件

### Windows 安装包

```shell
./gradlew :HMCL:makeWindowsInstaller
```

### 正式版本

开发构建为 `0.1.SNAPSHOT`；v0.1.0 发布构建使用：

```shell
BUILD_NUMBER=0 VERSION_TYPE=stable ./gradlew clean build :HMCL:makeWindowsInstaller
```

### 发布签名

```shell
./gradlew :HMCL:generateKlockSigningKey
HMCL_SIGNATURE_KEY=~/.klocklauncher/keys/klocklauncher-private.der ./gradlew clean makeExecutables makeDeb
```

公钥位于 `HMCL/src/main/resources/assets/hmcl_signature_publickey.der`。私钥不得提交或随产物分发。

## 项目结构

```text
HMCL/                 JavaFX 启动器与 Klock UI
HMCLCore/             游戏、下载、账户、Mod 核心
HMCLBoot/             启动入口
buildSrc/             构建、打包、图标补丁
tools/branding/       logo 生成
tools/installer/      Inno Setup 安装脚本
```

## LittleSkin

公共皮肤库的浏览、搜索、预览和下载使用 LittleSkin 匿名接口，无需登录。

LittleSkin OAuth 衣柜（读取/加入/改名/删除、选择角色、应用材质）尚未启用，需要：

- LittleSkin OAuth 应用 `client_id`
- 设备代码流白名单
- 测试账号授权

## 许可证

KlockLauncher 继承 HMCL 的 **GPLv3 + Additional Terms**。

- [LICENSE](LICENSE)
- [NOTICE](NOTICE)

修改版必须更改软件名称或版本号以与原版区分，并保留 HMCL 版权与许可证声明。

## 参与贡献

1. Fork 仓库并创建分支
2. 保持现有设计规范与代码风格
3. 提交前运行：

```shell
./gradlew clean build
./gradlew :HMCL:checkTranslations
```

4. 提交 Pull Request，说明改动范围、测试方式和截图

## 反馈

- [GitHub Issues](https://github.com/KlockTX/KlockLauncher/issues)
- [GitHub Releases](https://github.com/KlockTX/KlockLauncher/releases)
- 崩溃日志：附启动器导出的日志文件
- 安全/令牌问题：请勿公开贴出 token

## 致谢

- [HMCL](https://github.com/HMCL-dev/HMCL)
- [LittleSkin](https://littleskin.cn/)
- [PCL](https://github.com/Hex-Dragon/PCL2) 作为功能对照参考
- 所有 upstream 依赖与社区贡献者
