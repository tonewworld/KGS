# M2 · 焦点引擎接入 UI

| 项 | 值 |
|---|---|
| 依赖 | M1 |
| 预估 | 6 agent 小时 |
| 交付物 | `ui/home/HomeView.java`、`ui/input/InputRouter.java`、`ui/MainActivity.java` 修改 |
| 验收人 | 仓库所有者 |

---

## 目标

把已经写好并单测通过的 `FocusEngine` 接到真实 View 上，形成**输入 → 引擎 → 焦点变化 → 视觉反馈**的闭环。

本任务**不做**真实行分组和滚动（那是 M3），用**硬编码的 2 行 × 8 列**网格验证闭环。允许用真实 `GameItem` 数据填充。

---

## 交付物

```
app/src/main/java/com/kgs/shell/ui/home/HomeView.java
app/src/main/java/com/kgs/shell/ui/home/CardView.java
app/src/main/java/com/kgs/shell/ui/input/InputRouter.java
app/src/main/java/com/kgs/shell/ui/MainActivity.java      （修改）
```

---

## 接口

```java
public final class InputRouter {

    public interface Callback {
        void onMove(FocusDirection direction);
        void onConfirm();
        void onBack();
    }

    public InputRouter(Callback callback);

    /** KeyEvent.ACTION_DOWN / ACTION_UP 都传进来；已消费返回 true。 */
    public boolean handleKeyEvent(KeyEvent event);

    /** 摇杆，M8 实现；本任务可留空返回 false。 */
    public boolean handleGenericMotion(MotionEvent event);
}
```

```java
public class HomeView extends ViewGroup {

    /** 焦点变化时回调，Activity 用它更新提示/日志。 */
    public interface FocusListener {
        void onFocusChanged(String cardId);
    }

    public void setItems(List<GameItem> items);   // M2：内部按 8 列切行
    public String getFocusedId();
    public void focus(String cardId);
    public void setFocusListener(FocusListener listener);

    public interface ActivationListener {
        void onActivate(GameItem item);
    }

    public void setActivationListener(ActivationListener listener);
}
```

---

## 实施步骤

1. **InputRouter**：把 `KeyEvent` 映射为方向/确认/返回

   | keyCode | 动作 |
   |---|---|
   | `KEYCODE_DPAD_UP` / `19` | `onMove(UP)` |
   | `KEYCODE_DPAD_DOWN` / `20` | `onMove(DOWN)` |
   | `KEYCODE_DPAD_LEFT` / `21` | `onMove(LEFT)` |
   | `KEYCODE_DPAD_RIGHT` / `22` | `onMove(RIGHT)` |
   | `KEYCODE_DPAD_CENTER` / `23`, `KEYCODE_ENTER` / `66` | `onConfirm()` |
   | `KEYCODE_BACK` / `4` | `onBack()` |

   重复键节流：`event.getRepeatCount() > 0` 时，若距上次处理 < **90ms** 则丢弃。

2. **HomeView 布局（M2 简化版）**
   - 卡片尺寸：宽 `160dp`、高 `200dp`，间距 `12dp`，行间距 `24dp`
   - 每 8 张一行，垂直居中排布
   - `onMeasure` 计算总宽高；`onLayout` 逐行逐列摆放

3. **焦点节点构建**
   - 在 `onLayout` 结束后遍历子 View，用其在 `HomeView` 中的坐标构造 `FocusNode(id, rowIndex, l, t, r, b)`
   - `id` 用 `packageName`（同一包只出现一次）
   - 调用 `engine.setNodes(nodes)`

4. **事件流**
   - `MainActivity.dispatchKeyEvent()` **先**交给 `InputRouter`，消费了就不调 `super`
   - `onMove` → `engine.move(dir)` → 成功则 `HomeView.focus(newId)`
   - `HomeView.focus(id)`：更新子 View 的选中态 → `invalidate()` → 回调 `FocusListener`

5. **视觉（临时版，M9 再打磨）**
   - 选中卡片：`scale=1.05`、白色 2dp 描边、完全不透明
   - 未选中：`alpha=0.55`
   - 用 `View.setScaleX/Y` 与 `setAlpha`，不要自己画

6. **确认**
   - `onConfirm` → 取当前 `GameItem` → `Toast` 显示包名（M5 替换为启动）

---

## 验收

### 1. 基础移动

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.kgs.shell/.ui.MainActivity
adb shell input keyevent 22 22 22
adb exec-out screencap -p > docs/shots/m2-right3.png
```

**预期**：焦点连续右移三张，不是停在同一张，也不是跳过。

### 2. 边界

```bash
adb shell input keyevent 21 21 21 21 21 21 21 21 21
```

**预期**：停在第 1 列，不越界、不崩溃、不丢焦点。

### 3. 行切换

```bash
adb shell input keyevent 20
adb exec-out screencap -p > docs/shots/m2-down.png
```

**预期**：焦点落到第二行**同列**卡片（不是第一张）。

### 4. 确认

```bash
adb shell input keyevent 23
adb logcat -s KGS
```

**预期**：Toast 出现，日志打印被激活的包名。

### 5. 死焦点检查

```bash
# 四个方向各按 5 次，交替
adb shell input keyevent 22 22 22 22 22 20 20 20 20 20 21 21 21 21 21 19 19 19 19 19
adb exec-out screencap -p > docs/shots/m2-random.png
```

**预期**：焦点始终可见、始终只有一张卡片高亮。

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 列表为空 | 不崩溃，显示空状态文案（可先 `Toast`） |
| 屏幕旋转 | 允许重建，重建后焦点回到第一张（M5 再做状态保持） |
| 快速连按（长按方向） | 每次移动一张，节流生效，不跳卡 |
| 一个包名重复出现 | `FocusEngine` 的 id 必须唯一，构建节点时去重 |

---

## 常见坑

1. **子 View 抢焦点**：卡片必须 `setFocusable(false)`，否则 D-pad 会被系统焦点系统接管，你的引擎收不到事件。
2. **`dispatchKeyEvent` 顺序**：必须在 `super` 之前拦截，否则 `ViewRootImpl` 先处理。
3. **`onLayout` 里调用 `setNodes` 会触发重排**：只更新节点，不要在 `setNodes` 里再 `requestLayout()`。
4. **坐标**：`FocusNode` 用的是 `HomeView` 本地坐标，不是屏幕坐标，二者混用会导致焦点乱跳。

---

## 提交

```
feat(M2): wire FocusEngine to HomeView with key input router
```
