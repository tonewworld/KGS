# M4 · 卡片渲染管线与缓存

| 项 | 值 |
|---|---|
| 依赖 | M3 |
| 预估 | 6 agent 小时 |
| 交付物 | `core/render/DefaultTileRenderer.java`、`TileCache.java`、`TileLoader.java`、`TileKeys.java` |
| 验收人 | 仓库所有者 |

---

## 目标

把 M2/M3 里的"临时卡片 View"换成**配方 → 渲染 → 缓存**的管线：卡片外观由 `TileRecipe` 描述，
渲染成 `Bitmap` 后进内存 LRU 与磁盘缓存，滚动时不再重复解码。

---

## 交付物

```
app/src/main/java/com/kgs/shell/core/render/TileKeys.java
app/src/main/java/com/kgs/shell/core/render/DefaultTileRenderer.java
app/src/main/java/com/kgs/shell/core/render/TileCache.java
app/src/main/java/com/kgs/shell/core/render/TileLoader.java
app/src/main/java/com/kgs/shell/ui/home/CardView.java      （改为画 Bitmap）
```

---

## 接口

```java
public final class TileKeys {
    /** 内容哈希：同样输入必得同样 key。 */
    public static String of(TileRecipe recipe, int widthPx, int heightPx, int themeVersion);
}
```

```java
public final class TileCache {
    public TileCache(File diskDir, long maxBytes);

    public Bitmap get(String key);                 // 内存命中返回，否则 null
    public void put(String key, Bitmap bitmap);    // 内存 + 异步落盘
    public Bitmap getFromDisk(String key);         // 同步，需在后台线程调用
    public void clear();
}
```

```java
public final class TileLoader {
    public interface Callback {
        void onLoaded(String key, Bitmap bitmap);
    }

    public TileLoader(TileRenderer renderer, TileCache cache, ExecutorService io);

    /** 主线程调用；命中缓存则同步回调，否则后台渲染后回调。 */
    public void load(TileRecipe recipe, int w, int h, Callback callback);

    /** 列表复用时取消挂起请求，避免回调错位。 */
    public void cancel(String key);
}
```

---

## 视觉规格（DefaultTileRenderer）

| 元素 | 规格 |
|---|---|
| 底 | 圆角矩形，半径来自 `recipe.cornerRadiusDp`；垂直渐变：accent 压暗 30% → `#151A21` |
| 图标 | `96dp`，居中偏上，圆角 `12dp` 裁剪 |
| 标题 | `16sp`，单行省略，距底 `16dp`，颜色 `#F2F5F8` |
| 副标题 | `12sp`，`#93A1B0`，可为空 |
| 角标 | 右上角 pill，高 `20dp`，`10sp` 白字 |
| 进度环 | 底部细环，`3dp`，accent 色，`progress ≥ 0` 时绘制 |

**焦点态不参与渲染**：缩放、描边、提亮由 `CardView` 用属性动画完成。
这样同一张 Bitmap 在"聚焦/未聚焦"两种状态下复用，缓存才有意义。

---

## 实施步骤

1. `TileKeys.of()`：把 recipe 的所有字段 + 尺寸 + `themeVersion`（主题名哈希）拼成字符串，取 SHA-1。
2. `DefaultTileRenderer.render()`：纯 Canvas 绘制，不读主题单例，所有参数从 `recipe` 来。
3. `TileCache`：
   - `LruCache<String, Bitmap>`，上限 `Runtime.maxMemory() / 6`
   - 磁盘：`context.getCacheDir()/tiles`，文件名 = key，PNG
   - 落盘放在单独的单线程 executor，别阻塞渲染
4. `TileLoader`：
   - 内存命中 → 回调
   - 否则后台线程：磁盘命中 → 解码 → 回填内存 → 回调；未命中 → 渲染 → 存内存 + 落盘 → 回调
   - 回调切回主线程（`Handler(Looper.getMainLooper())`）
5. `CardView`：持有 `key`，`onDraw` 画 Bitmap；Bitmap 未就绪时画占位（纯色圆角）。

---

## 验收

### 1. 缓存命中

```bash
adb logcat -s KGS
# 进入主页，退出，再进
adb shell am start -n com.kgs.shell/.ui.MainActivity
```

**预期**：第二次进入日志出现 `tile: memory hit` 或 `tile: disk hit`，且无 `render` 日志。

### 2. 滚动性能

```bash
adb shell dumpsys gfxinfo com.kgs.shell reset
# 连续右移 + 下移 15 秒
adb shell dumpsys gfxinfo com.kgs.shell
```

**预期**：`Janky frames` < 5%，`90th percentile` < 16ms。

### 3. 内存

```bash
adb shell dumpsys meminfo com.kgs.shell | Select-String "TOTAL PSS"
```

**预期**：< 150 MB，且反复滚动后不持续增长。

### 4. 主题变化后失效

- 切主题（M6 提供入口）
- **预期**：卡片重绘，日志显示缓存未命中（key 变化）

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 应用无图标 | 画占位（首字母 + 纯色），不崩溃 |
| 图标超大（1024×1024） | 先缩放到 96dp 再绘制，别直接画原图 |
| 磁盘写失败 | 忽略，退化为纯内存缓存 |
| 快速滚动导致大量请求 | `cancel` 生效，无内存泄漏 |
| 同一 key 并发请求 | 只渲染一次（可加 `ConcurrentHashMap` 去重） |

---

## 常见坑

1. **key 里必须包含尺寸**：不同尺寸渲染结果不同，共用 key 会糊。
2. **不要在 `onDraw` 里创建 Paint/Bitmap**：全部成员变量复用。
3. **`LruCache` 的 sizeOf 用字节**：`bitmap.getByteCount()`，不是数量。
4. **磁盘缓存要有上限**：超过 100MB 清一次，否则用户手机会骂人。

---

## 提交

```
feat(M4): content-addressed tile pipeline with memory and disk cache
```
