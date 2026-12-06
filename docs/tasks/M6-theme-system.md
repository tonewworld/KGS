# M6 · 主题系统与降级

| 项 | 值 |
|---|---|
| 依赖 | M4 |
| 预估 | 6 agent 小时 |
| 交付物 | `core/theme/ThemeManager.java`、`app/src/debug/assets/themes/broken.json`、UI 取色改造 |
| 验收人 | 仓库所有者 |

---

## 目标

让"换主题"成为运行时行为：切换后颜色、圆角、间距、动画时长立即生效，**不重启、不重新打包**；
并且任何非法主题都只能降级，不能崩溃。

---

## 交付物

```
app/src/main/java/com/kgs/shell/core/theme/ThemeManager.java
app/src/debug/assets/themes/broken.json          （仅 debug 构建，用于测试降级）
app/src/main/java/com/kgs/shell/ui/home/HomeView.java   （改为读 ThemeTokens）
app/src/main/java/com/kgs/shell/ui/home/CardView.java
app/src/main/java/com/kgs/shell/ui/detail/DetailOverlay.java
```

---

## 接口

```java
public final class ThemeManager {

    public interface Listener {
        void onThemeChanged(ThemeTokens tokens, int themeVersion);
    }

    public static ThemeManager get(Context context);

    public ThemeTokens tokens();
    public String currentName();                     // 资产文件名，如 "dark.json"
    public List<String> available();                 // ThemeLoader.listThemes()
    public void apply(String assetName);             // 立即生效并持久化
    public void addListener(Listener listener);
    public void removeListener(Listener listener);

    /** 主题内容哈希，用于卡片缓存 key。 */
    public int themeVersion();
}
```

---

## 实施步骤

1. `ThemeManager` 单例：
   - 构造时读 `SharedPreferences` 的 `theme_name`，缺省 `dark.json`
   - 通过 `ThemeLoader` 加载；失败则用 `ThemeTokens.darkDefault()`
   - `apply()` 后 `themeVersion = tokens().asMap().hashCode()`，通知监听者
2. UI 取色：所有硬编码颜色改为 `theme.tokens().color(KEY_*, fallback)`；`onThemeChanged` 里 `requestLayout() + invalidate()`。
3. 卡片缓存失效：`TileKeys.of()` 传入 `themeVersion`（M4 已预留参数）。
4. 临时切换入口（M7 会替换）：`tools` 行的"设置"卡片，确认时循环切换 `available()` 中的主题。
5. 新增 `app/src/debug/assets/themes/broken.json`，内容故意非法：

   ```json
   { "color.bg": "#ZZZZZZ", "dim.cardRadius": "not-a-number", "unknown.key": "keep-me" }
   ```

   仅 debug 构建可见，用于验证降级。

---

## 验收

### 1. 运行时切换

```bash
adb shell input keyevent 20 20 23      # 走到工具行，确认
adb exec-out screencap -p > docs/shots/m6-theme-a.png
adb shell input keyevent 23
adb exec-out screencap -p > docs/shots/m6-theme-b.png
```

**预期**：两次截图配色明显不同，且**没有重启 Activity**（`dumpsys` 里 Activity 实例不变）。

### 2. 降级不崩

- 把 `broken.json` 复制到 `app/src/main/assets/themes/`（或直接在 debug 构建里选中它）
- 重启应用

**预期**：正常启动，使用默认主题，`logcat` 出现 `theme: fallback`，**无 crash**。

### 3. 缓存失效

- 切换主题后滚动列表

**预期**：卡片重新渲染（`logcat` 无 memory hit），颜色正确。

### 4. 持久化

```bash
adb shell am force-stop com.kgs.shell
adb shell am start -n com.kgs.shell/.ui.MainActivity
```

**预期**：仍是上次选择的主题。

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 主题文件不存在 | 回退默认，日志警告 |
| 缺 1 个键 | 该键回退默认，其余生效 |
| 值类型错误（数字写了字符串） | 该键回退默认 |
| 未知键 | 保留，不报错 |
| 主题目录为空 | 使用 `darkDefault()` |

---

## 常见坑

1. **`themeVersion` 必须参与缓存 key**，否则换肤后还是旧图。
2. **不要在 `onDraw` 里查 `SharedPreferences`**，令牌一次性读进内存。
3. **`apply()` 要在主线程**，因为会触发 `requestLayout`。
4. 主题名用文件名而不是显示名，避免中文路径问题（资产名只能是 ASCII）。

---

## 提交

```
feat(M6): runtime theme switching with graceful degradation
```
