# KlockLauncher

![KlockLauncher logo](HMCL/image/klocklauncher.png)

KlockLauncher（KL）是基于 [HMCL](https://github.com/HMCL-dev/HMCL) 的社区增强发行版。它在保留 HMCL 跨平台、加载器与整合包格式覆盖的基础上，重做了桌面视觉，并补齐任务中心、皮肤库、前置依赖、崩溃急救和本地音乐播放等体验。

> KlockLauncher 是 HMCL 的修改版，不是 HMCL 官方发行版，与 HMCL 团队、Mojang 或 Microsoft 均无隶属关系。

当前版本：**0.1.0**（首个公开版本）。

- 仓库：https://github.com/KlockTX/KlockLauncher
- Release：https://github.com/KlockTX/KlockLauncher/releases/tag/v0.1.0

## 功能

- **跨平台启动器**：Windows / Linux / macOS，继承 HMCL 的版本安装、Java 管理、整合包、Forge/Fabric/NeoForge/Quilt 等能力
- **Klock 设计系统**：固定浅色主题、蓝紫主色、12px 圆角卡片、统一按钮与侧栏状态
- **首次引导**：语言、游戏目录、Java 运行时确认
- **任务中心**：统一查看下载、安装和后台任务
- **公共皮肤库**：LittleSkin 皮肤/披风浏览、搜索、最新/最多点赞排序、Steve/Alex 模型筛选、3D 预览、下载、应用
- **我的皮肤**：本地导入、删除、全部/皮肤/披风/默认皮肤筛选、默认 Steve/Alex/Ari 等皮肤、拖拽排序、Classic/Alex 模型选择、替换纹理
- **查找玩家**：按玩家名/UUID 查询 Mojang 皮肤并保存到我的皮肤
- **前置依赖**：下载 Mod 时解析 required/optional/embedded 依赖，支持一键安装全部必需前置、已安装检测、缺失确认、递归依赖、游戏版本/加载器匹配
- **崩溃急救**：崩溃原因分析、日志导出、帮助文档入口、打开对应实例管理
- **下载源测速**：测试官方/镜像源并自动选择较快源
- **本地音乐播放器**：WAV/AIFF 选择、播放、停止
- **Windows 体验**：安装包、便携包、exe 图标补丁、开始菜单快捷方式

## 界面

默认主题使用 Klock 蓝紫色板，不做 Monet 动态取色。样式集中在：

- `HMCL/src/main/resources/assets/css/klock.css`
- `HMCL/src/main/resources/assets/themes/hmcl.default/manifest.json`


## 环境要求

- 运行：Java 17 或更高版本
- 构建：JDK 17+；推荐 JDK 25
- Windows 安装包：Inno Setup 6（仅构建安装包时需要）

## 构建

```shell
# 构建 jar / exe / sh / deb / portable zip
./gradlew clean build

# Windows 安装包
./gradlew :HMCL:makeWindowsInstaller
```

产物位于 `HMCL/build/libs` 和 `HMCL/build/installer`，并自动生成 SHA-1 / SHA-256 / SHA-512 校验文件。

### 版本号

- 开发构建：`0.1.SNAPSHOT`
- 正式发布：使用 `BUILD_NUMBER=0 VERSION_TYPE=stable` 构建为 `0.1.0`

## 发布签名

发布构建使用 KlockLauncher 独立 RSA 密钥：

```shell
./gradlew :HMCL:generateKlockSigningKey
HMCL_SIGNATURE_KEY=~/.klocklauncher/keys/klocklauncher-private.der ./gradlew clean makeExecutables makeDeb
```

公钥固定在 `HMCL/src/main/resources/assets/hmcl_signature_publickey.der`，指纹固定在构建脚本中。私钥不得提交或随产物分发。

## 图标与品牌

当前 logo 为原创「六边形粗线时钟」单色图标：六边形轮廓与三条相隔 120° 的指针。

- 源文件：`HMCL/image/klocklauncher.svg`
- 生成脚本：`tools/branding/generate_klock_icons.py`
- 输出：SVG、PNG 多尺寸、Windows ICO、macOS PNG

## LittleSkin

公共皮肤库的浏览、搜索、预览和下载使用 LittleSkin 匿名接口，不需要登录。

LittleSkin OAuth 衣柜（读取/加入/改名/删除、选择角色、应用材质）尚未启用，原因是需要：

- LittleSkin OAuth 应用的 `client_id`
- 设备代码流白名单审核
- 测试账号授权

OAuth 方案与权限范围属于内部开发资料，不随公开仓库分发。

## 项目结构

```text
HMCL/                 JavaFX 启动器与 Klock UI
HMCLCore/             HMCL 核心：游戏、下载、账户、Mod
HMCLBoot/             启动器入口
buildSrc/             构建与打包逻辑
tools/branding/       logo 生成
tools/installer/      Inno Setup 安装脚本

```

## 许可证

KlockLauncher 继承 HMCL 的 **GPLv3 + Additional Terms**。

- 完整条款：[LICENSE](LICENSE)
- 修改与归属说明：[NOTICE](NOTICE)
- 修改版必须更改软件名称或版本号以与原版区分
- 必须保留 HMCL 版权与许可证声明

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

- Issues：GitHub Issues
- 崩溃日志：请附 `HMCL/build/logs` 或启动器导出的日志
- 安全问题：请勿公开敏感 token，先通过私密渠道联系维护者

## 致谢

- [HMCL](https://github.com/HMCL-dev/HMCL)
- [LittleSkin](https://littleskin.cn/)
- [PCL](https://github.com/Hex-Dragon/PCL2) 作为功能对照参考
- 所有 upstream 依赖与社区贡献者
