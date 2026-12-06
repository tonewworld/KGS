# M7 · 设置页

| 项 | 值 |
|---|---|
| 依赖 | M6 |
| 预估 | 2 agent 小时 |
| 交付物 | `ui/settings/SettingsOverlay.java`、排序偏好接入 |
| 验收人 | 仓库所有者 |

---

## 目标

把 M6 里"点一下就换主题"的临时入口，换成真正的设置页：主题、排序、隐藏的应用、关于。

---

## 交付物

```
app/src/main/java/com/kgs/shell/ui/settings/SettingsOverlay.java
app/src/main/java/com/kgs/shell/ui/home/HomeRowBuilder.java   （接排序模式）
app/src/main/java/com/kgs/shell/data/Prefs.java               （集中管理 key）
```

---

## 界面结构（纵向列表，可焦点）

| 项 | 类型 | 行为 |
|---|---|---|
| 主题 | 单选 | 列出 `ThemeManager.available()`，确认即切换 |
| 排序 | 单选 | 名称 / 最近使用 / 安装时间 |
| 隐藏的应用 | 多选 | 列出游戏，勾选即隐藏/恢复 |
| 关于 | 文本 | 版本号、构建时间、开源声明 |

**排序模式**

```java
public enum SortMode { NAME, RECENT, INSTALLED }
```

`HomeRowBuilder.build(items, mode, nowMs)` 按模式排序 `games` 行；`recent` 行始终按时间倒序，不受影响。

---

## 实施步骤

1. `Prefs`：集中定义 key（`theme_name`、`sort_mode`、`hidden_packages`），避免字符串散落。
2. `SettingsOverlay` 用与主页一致的焦点模型：每项一个 `FocusNode`，上下移动，左右切换选项，确认执行。
3. 设置变更后立即生效：写入 `Prefs` → 重建 `HomeRow` → 回主页并刷新。
4. 返回键关闭设置，焦点回到"设置"卡片。

---

## 验收

### 1. 排序生效

```bash
# 设置 → 排序 → 最近使用
adb shell input keyevent 20 23 20 23 4
adb exec-out screencap -p > docs/shots/m7-sort.png
```

**预期**：主页游戏顺序变化；重启后仍保持。

### 2. 隐藏生效

- 设置 → 隐藏的应用 → 勾选一个 → 返回

**预期**：该卡片从主页消失；再次进入设置可恢复。

### 3. 主题切换

- 设置 → 主题 → 选第二项

**预期**：立即变色，不重启。

### 4. 焦点

```bash
adb shell input keyevent 4
```

**预期**：从设置返回后，焦点在"设置"卡片上。

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 隐藏了所有游戏 | 主页只显示 `tools` 行 + 空状态提示 |
| 主题文件被删 | 回退默认 |
| 设置在打开时数据刷新 | 不崩溃，列表就地更新 |

---

## 常见坑

- 设置项不要用 `RecyclerView`：项数少，手写布局更可控，也避免焦点复用问题。
- 单选/多选的状态存在 `Prefs`，**不要存在 View 上**，否则旋转重建丢失。
- `hidden_packages` 用 `StringSet`，注意 `SharedPreferences` 返回的集合**不可直接修改**，要复制。

---

## 提交

```
feat(M7): settings overlay with theme, sort and hidden apps
```
