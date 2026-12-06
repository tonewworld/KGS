# M5 · 详情页、启动、焦点恢复

| 项 | 值 |
|---|---|
| 依赖 | M4 |
| 预估 | 4 agent 小时 |
| 交付物 | `ui/detail/DetailOverlay.java`、`data/UsageStore.java`、`MainActivity.java` 修改 |
| 验收人 | 仓库所有者 |

---

## 目标

确认键进入详情，能启动游戏、能返回，**返回后焦点回到进入前那张卡**。同时开始记录"最近使用"，为主页 `recent` 行供数。

---

## 交付物

```
app/src/main/java/com/kgs/shell/ui/detail/DetailOverlay.java
app/src/main/java/com/kgs/shell/data/UsageStore.java
app/src/main/java/com/kgs/shell/ui/MainActivity.java     （修改：显示/隐藏 overlay）
app/src/main/java/com/kgs/shell/ui/home/HomeView.java    （修改：setActivationListener）
```

---

## 接口

```java
public final class UsageStore {
    public UsageStore(Context context);
    public void recordLaunch(String packageName, long whenMs);
    public long lastUsed(String packageName);          // 无记录返回 0
    public Map<String, Long> all();
}
```

```java
public final class DetailOverlay extends FrameLayout {
    public interface Callback {
        void onLaunch(GameItem item);
        void onHide(GameItem item);
        void onClose();
    }

    public DetailOverlay(Context context, Callback callback);
    public void show(GameItem item, Bitmap cover);
    public void hide();
    public boolean isShowing();
}
```

---

## 交互规格

| 输入 | 行为 |
|---|---|
| 主页按确认 | 显示详情，背景压暗 60%，焦点引擎**冻结**（不接受移动） |
| 详情内按返回 | 关闭详情，焦点回到原卡片 |
| 详情内"启动" | `startActivity(launchIntent)` + `UsageStore.recordLaunch` |
| 详情内"隐藏" | 调用 `GameRepository.setHidden(pkg, true)` → 回主页并刷新 |
| 从游戏返回 App | 不清空焦点；主页保持原状 |

**焦点冻结**：详情打开时 `InputRouter` 只处理 `BACK` 与 `CONFIRM`，忽略方向键。

---

## 实施步骤

1. `UsageStore`：`SharedPreferences` 存 `pkg -> timestamp`（`String`，JSON 或 `key` 前缀均可）。
2. `DetailOverlay` 布局：
   - 顶部：大封面（复用 M4 渲染的 Bitmap，尺寸 `320×400dp`）
   - 中部：标题、包名、最近游玩时间
   - 底部：两个按钮"启动 / 隐藏"，可获得焦点
3. 显示/隐藏用 `alpha` + `translationY` 动画，`300ms`。
4. `MainActivity` 持有 `DetailOverlay`，`onBackPressed` 优先关详情。
5. 启动成功后回到主页，**不要**在 `onResume` 里重置焦点。

---

## 验收

### 1. 进入与返回

```bash
adb shell input keyevent 22 22 23        # 移到第 3 张并确认
adb exec-out screencap -p > docs/shots/m5-detail.png
adb shell input keyevent 4               # 返回
adb exec-out screencap -p > docs/shots/m5-back.png
```

**预期**：返回后第 3 张仍是焦点（对比两张截图）。

### 2. 启动游戏

```bash
adb shell input keyevent 22 23 23        # 进详情 → 启动
adb shell dumpsys activity activities | Select-String "mResumedActivity"
```

**预期**：前台变成被启动的游戏包名（或系统桌面，若该应用无启动入口）。

### 3. 最近使用记录

```bash
adb shell run-as com.kgs.shell cat shared_prefs/kgs_usage.xml
```

**预期**：出现刚启动的包名与时间戳。

### 4. 隐藏

- 详情页选"隐藏" → 返回主页

**预期**：该卡片消失，且重启应用后仍不出现。

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 应用无 `launchIntent` | Toast "无法启动"，不崩溃 |
| 启动抛 `ActivityNotFoundException` | 捕获，Toast，记录日志 |
| 详情打开时旋转屏幕 | 关闭详情（简单处理），不崩溃 |
| 连续快速按确认 | 只打开一次详情 |

---

## 常见坑

1. **不要在 `onResume` 里 `engine.setNodes(...)`**：会重置当前焦点。
2. **启动游戏后 App 进入后台**：`onPause` 里不要清空任何状态。
3. **`DetailOverlay` 的按钮也要能被方向键选中**：给它们建 `FocusNode` 或直接固定焦点在"启动"上。

---

## 提交

```
feat(M5): detail overlay with launch, hide and focus restore
```
