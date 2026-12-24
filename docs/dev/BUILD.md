# 构建、测试与设备验收

> 状态：现行 · 适用 3.4.0（versionCode 75）· 核对 commit 08d26be + 本次工作区 · 改行为须同步本文件

## 0. 环境

| 项 | 值 |
|---|---|
| JDK | 17（`compileOptions` 与 `kotlinOptions` 都是 17） |
| Android SDK | compileSdk / targetSdk 35，minSdk 26 |
| Gradle | 8.9（wrapper） |
| AGP | 8.7.3 |
| 依赖 | 见 [ARCHITECTURE.md](ARCHITECTURE.md) §8 |

## 1. 构建

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk

./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # JVM 单测
```

- 本机没有 `local.properties` 时用 `ANDROID_HOME`；仓库里的 `local.properties` 不要提交。
- 资源不多，冷启动整包约 30s（aarch64 走 qemu 时略慢）。

## 2. 测试

- 只有 `app/src/test` 的 JVM 单测（31 个文件），没有 `androidTest`。
- 单测不碰 `Context` / `SharedPreferences`；需要时把逻辑搬到纯函数（见 [verify](../../.agents/skills/verify/SKILL.md)）。
- UI 与播放按 [UI §11](UI.md) 和 [PLAYBACK §7](PLAYBACK.md) 验收。

## 3. CI

`.github/workflows/android.yml`：

1. JDK 17 + Gradle 缓存；
2. `./gradlew testDebugUnitTest`；
3. `./gradlew assembleDebug`；
4. 上传 `app/build/outputs/apk/debug/*.apk` 为 `PageLilt-debug`（找不到就失败）。

CI 不跑 release、不碰签名；签名只在本地。

## 4. 签名与覆盖安装

正式签名放仓库根 `keystore.properties`（已在 `.gitignore`，不要提交）：

```properties
storeFile=/path/to/release.jks
storePassword=...
keyAlias=bookvoice
keyPassword=...
```

- 没有这个文件时，release 回退到 **debug 签名**，方便本地覆盖安装、保留数据。
- `applicationId` 是 `io.github.muzimi2.pagelilt`，与「书声 / BookVoice」（`io.github.mungbean2435.bookvoice`）及更早的「听书」（`io.github.mungbean2435.tingshu`）都是独立 App，数据不互通（走备份导出/导入）。同一包名覆盖安装须同签名且版本码不回退。
- 当前 release 不混淆（`isMinifyEnabled = false`）；要开混淆前先确认 jsoup / media3 的 keep 规则。

## 5. 设备验收

安装：`adb install -r app/build/outputs/apk/debug/app-debug.apk`。

冒烟路径（每次发版至少跑一遍）：

1. 首启 → 免责 → 引导 5 步 → 书架。
2. 导入一本 TXT 和一本 EPUB（含插图）→ 封面、目录、分卷正确。
3. 打开书 → 定位到上次段 → 点句起听。
4. 播放：首声、跨块、切章、锁屏/通知栏控制。
5. 飞行模式 30s → 恢复网络 → 自动续播。
6. 缓存本章 `n/m` → 停止 → 再开命中。
7. 设置 → TTS 配置：新增/编辑/试听/删除；系统 TTS 无 Key 可用。
8. 备份导出 → 导入 → 进度/书签/规则/设置回来，Key 不回来。

## 6. 常见构建失败

| 现象 | 原因 | 处理 |
|---|---|---|
| `AAPT2 Daemon startup failed` | aarch64 上跑 x86_64 的 aapt2 | 见 §7 |
| `SDK location not found` | 没有 `local.properties` / `ANDROID_HOME` | 设 `ANDROID_HOME` |
| Gradle wrapper 下载失败 | 网络 | 用本地 Gradle 8.9 直接构建，或换镜像 |
| 单测找不到 JDK | `JAVA_HOME` 不对 | 指向 JDK 17 |

## 7. 附录：在 arm64 Linux 上构建

Android SDK 自带的 `aapt2` / `zipalign` 是 **x86_64 ELF**，在 aarch64 上直接跑会报 `AAPT2 Daemon #0: Daemon startup failed`。

绕法：用 `qemu-user-static` 跑 x86_64 版 aapt2，只影响资源编译，JDK / Kotlin 仍是原生 arm64。

```bash
apt-get install -y qemu-user-static binutils

# aapt2 只依赖 glibc / libgcc，解一份 x86_64 的 glibc 出来
mkdir -p /opt/x86root
dpkg-deb -x libc6_*_amd64.deb /opt/x86root
dpkg-deb -x libgcc-s1_*_amd64.deb /opt/x86root
ln -sfn usr/lib64 /opt/x86root/lib64
ln -sfn usr/lib   /opt/x86root/lib

# 版本必须与 AGP 匹配：AGP 8.7.3 对应 aapt2 12006047
cp ~/.gradle/caches/.../aapt2-8.7.3-12006047-linux/aapt2 /opt/aapt2-x86_64

# 包装脚本：用 qemu 执行 x86_64 的 aapt2
cat > /opt/aapt2 <<"WRAP"
#!/bin/sh
exec /usr/bin/qemu-x86_64-static -L /opt/x86root /opt/aapt2-x86_64 "$@"
WRAP
chmod +x /opt/aapt2

# 用户级 gradle.properties，不进仓库
echo android.aapt2FromMavenOverride=/opt/aapt2 >> ~/.gradle/gradle.properties
```

限制：只验证过 `assembleDebug`；`assembleRelease` 还要给 `zipalign` 做同样的包装。
