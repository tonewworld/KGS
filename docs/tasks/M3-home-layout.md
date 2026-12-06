# M3 · 主页行布局与滚动

| 项 | 值 |
|---|---|
| 依赖 | M2 |
| 预估 | 5 agent 小时 |
| 交付物 | `ui/home/HomeRow.java`、`ui/home/HomeRowBuilder.java`、`HomeView.java` 重写布局 |
| 验收人 | 仓库所有者 |

---

## 目标

把 M2 的"硬编码 8 列网格"换成真实的**横向行 + 行内滚动 + 容器纵向滚动**，并接上真实数据分组。

---

## 交付物

```
app/src/main/java/com/kgs/shell/ui/home/HomeRow.java
app/src/main/java/com/kgs/shell/ui/home/HomeRowBuilder.java
app/src/test/java/com/kgs/shell/ui/home/HomeRowBuilderTest.java
app/src/main/java/com/kgs/shell/ui/home/HomeView.java   （重写布局与滚动）
```

---

## 数据模型

```java
public final class HomeRow {
    public final String id;         // "recent" | "games" | "tools"
    public final String title;      // 行标题，可为 null（不显示）
    public final List<HomeCard> cards;
}

public final class HomeCard {
    public final String id;         // 稳定 id，用于 FocusEngine
    public final String title;
    public final String subtitle;
    public final String packageName; // 工具卡为 null
    public final Kind kind;          // GAME | ACTION
    public final String accentHex;   // 可空
    public final long lastUsedMs;
}
```

```java
public final class HomeRowBuilder {
    public static List<HomeRow> build(List<GameItem> items, long nowMs);
}
```

**分组规则**

| 行 | 内容 | 出现条件 |
|---|---|---|
| `recent` | `lastUsedMs > 0` 的游戏，按时间倒序，最多 8 个 | 非空才显示 |
| `games` | 所有 `game == true` 的项，按名称排序 | 非空才显示 |
| `tools` | 固定一张"设置"动作卡 | 始终显示 |

> `lastUsedMs` 在 M3 阶段可以全为 0，此时 `recent` 行不出现——这是正确行为，不要造假数据。

---

## 布局规格

| 参数 | 值 | 来源 |
|---|---|---|
| 卡片宽 | `160dp` | 常量 `CardSpec.WIDTH_DP` |
| 卡片高 | `200dp` | `CardSpec.HEIGHT_DP` |
| 行内间距 | `12dp` | 主题令牌 `dim.cardGap` |
| 行间距 | `28dp` | 常量 |
| 行标题高 | `32dp` | 常量 |
| 页面左右留白 | `48dp` | 常量 |

**滚动模型**

- 每行独立维护 `float scrollX`（正数表示内容左移）
- 整个 `HomeView` 维护 `float scrollY`
- 不用 `View.scrollTo`，在 `onLayout` 里按偏移摆放子 View，然后 `invalidate()`
- 滚动动画用 `ValueAnimator`（`DecelerateInterpolator`，180ms）

---

## 实施步骤

1. 实现 `HomeRowBuilder` + 单测（分组、排序、空行过滤）。
2. `HomeView` 改为按 `List<HomeRow>` 渲染：
   - `setRows(List<HomeRow>)` 重建子 View 与 `FocusNode`
   - 行的 `groupId` = 行索引
3. 焦点移动后调用 `ensureVisible(node)`：
   - 水平：若卡片左边 < 留白 或 右边 > 宽度-留白，则调整该行 `scrollX`
   - 垂直：若卡片顶部 < 0 或 底部 > 高度，则调整 `scrollY`
4. `ensureVisible` 用动画滚动；连续快速输入时**打断上一个动画**，直接设终点。
5. 行标题用 `TextView` 或直接在 `onDraw` 里画，二选一（推荐 `onDraw`，少一层 View）。

---

## 验收

### 1. 分组正确

```bash
adb logcat -s KGS
```

**预期**：日志打印 `rows: recent=0, games=12, tools=1`（具体数字随设备）。

### 2. 行内滚动

```bash
# 在第一行连续右移，直到超过可视宽度
adb shell input keyevent 22 22 22 22 22 22 22 22
adb exec-out screencap -p > docs/shots/m3-row-scroll.png
```

**预期**：行内容整体左移，焦点卡片始终完整可见（不贴边、不被裁）。

### 3. 行间切换

```bash
adb shell input keyevent 20
adb shell input keyevent 19
```

**预期**：下行落在同列；上行回到原卡片，不回到第 1 张。

### 4. 纵向滚动

- 临时把 `games` 行数造到 6 行（或缩小屏幕 `adb shell wm size 1080x1200`）
- 从上往下走到底

**预期**：容器整体上移，最后一行完整可见，不越界。

### 5. 性能

```bash
adb shell dumpsys gfxinfo com.kgs.shell reset
# 连续移动 10 秒
adb shell dumpsys gfxinfo com.kgs.shell
```

**预期**：`Janky frames` < 10%（M4 会进一步优化到 5%）。

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 只有 1 行 | 上下移动无效，不崩溃 |
| 某行只有 1 张卡 | 左右移动无效 |
| 卡片数 < 可视宽度 | 不出现空白滚动 |
| 快速连按导致动画叠加 | 打断旧动画，位置正确 |

---

## 常见坑

1. **`onLayout` 里改 `scrollX` 会递归**：用 `post()` 或标志位避免。
2. **`ValueAnimator` 泄漏**：`onDetachedFromWindow` 里 cancel。
3. **焦点与滚动不同步**：先算目标偏移，再动画；动画过程中不要重新构建节点（节点坐标应基于**逻辑位置**，不是动画中间态）。
4. **行标题参与焦点**：标题不可聚焦，不要给它建 `FocusNode`。

---

## 提交

```
feat(M3): real row layout with per-row horizontal scrolling
```
