# PageLilt 图标交付规范

![圆形与圆角方形桌面预览](../../assets/icon/pagelilt-preview.png)

上图用 Debug APK 中的前景和背景模拟不同遮罩，下排为 48 px。实际裁切由桌面决定。

## 设计与源文件

[可编辑 SVG](../../assets/icon/pagelilt.svg) 使用 108 × 108 坐标。米白纸面 `#F5EBD8` 铺满画布。墨蓝书页 `#173653` 在底部留一道书脊，琥珀声波 `#EC8823` 的两侧顺着翻页方向弯曲，中央一笔像书签。设计理由见 [ADR 0005](../adr/0005-launcher-icon.md)。

- `paper` 是不透明背景，`mark` 是透明底前景。前景主体保持在以 (54, 54) 为圆心、半径 33 的安全区内。不要烘焙系统圆角、阴影或文字。
- 独立展示用的 `use` 将图形绕中心放大 1.35 倍。传统图标使用同一构图，圆角方形半径 24，圆形半径 54。
- [512 px](../../assets/icon/pagelilt-512.png) 用于 README，[1024 px](../../assets/icon/pagelilt-1024.png) 用于大图展示。`icon.svg` 和 `icon-*.png` 是原折角版，仅供回顾。

## 重建与验收

安装 Python 3 和 `rsvg-convert`，在仓库根目录运行 `python3 assets/icon/build_icons.py`。脚本读取 SVG，导出两张独立图与下表中的资源。Android 工程沿用 `mipmap-anydpi-v26` 的前景和背景引用。

| 输出边长（px） | mdpi | hdpi | xhdpi | xxhdpi | xxxhdpi |
|---|---:|---:|---:|---:|---:|
| 自适应前景和背景 | 108 | 162 | 216 | 324 | 432 |
| 传统圆形和圆角方形 | 48 | 72 | 96 | 144 | 192 |

构建 APK 后检查所有密度的背景完全不透明，前景没有越出安全区。以圆形和圆角方形遮罩在白色、浅色、深色背景下检查四周，缩至 48 px 核对书脊和声波没有粘连。更新图形后同步替换预览。
