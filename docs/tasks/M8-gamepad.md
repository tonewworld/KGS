# M8 · 手柄与输入适配

| 项 | 值 |
|---|---|
| 依赖 | M2 |
| 预估 | 2 agent 小时 |
| 交付物 | `ui/input/GamepadAxes.java`、`InputRouter` 扩展、连接提示 |
| 验收人 | 仓库所有者 |

---

## 目标

让系统**真正手柄可玩**：十字键、左摇杆、A/B 都能操作；插拔手柄有提示；不依赖具体手柄型号。

---

## 交付物

```
app/src/main/java/com/kgs/shell/ui/input/GamepadAxes.java
app/src/main/java/com/kgs/shell/ui/input/InputRouter.java   （扩展 handleGenericMotion）
app/src/main/java/com/kgs/shell/ui/input/GamepadWatcher.java（可选：连接监听）
```

---

## 规格

### 轴映射

| 轴 | 常量 | 用途 |
|---|---|---|
| 左摇杆 X | `AXIS_X` | 左右 |
| 左摇杆 Y | `AXIS_Y` | 上下 |
| 十字键 X | `AXIS_HAT_X` | 左右（优先于摇杆） |
| 十字键 Y | `AXIS_HAT_Y` | 上下 |

### 处理规则

- **死区**：`0.4`，低于阈值不产生移动
- **量化**：取绝对值较大的轴作为主方向；同轴正负决定方向
- **重复**：首次触发立即移动，之后每 `180ms` 重复一次（按住不放连续移动）
- **回中**：轴回到死区内时重置重复计时器

### 按键

| 按键 | 动作 |
|---|---|
| `BUTTON_A` | 确认 |
| `BUTTON_B` | 返回 |
| `BUTTON_L1` / `R1` | 上一行 / 下一行（可选） |

### 连接提示

监听 `InputManager.getInputDeviceIds()`，手柄接入时在主页底部显示一行 `已连接：<设备名>`，3 秒后淡出。

---

## 实施步骤

1. `GamepadAxes`：把 `MotionEvent` 转成 `(FocusDirection, repeat)`，内部维护上次触发时间。
2. `InputRouter.handleGenericMotion`：`ACTION_MOVE` 时调用 `GamepadAxes`，产生移动就回调 `onMove`。
3. `InputRouter.handleKeyEvent` 增加 `BUTTON_A/B` 映射。
4. `GamepadWatcher`：`InputManager.InputDeviceListener`，注册/注销在 `onResume/onPause`。
5. 按键提示**不要画具体手柄图标**（A/B 位置因厂商而异），用文字"确认 / 返回"。

---

## 验收

### 1. 十字键（无需实体手柄）

```bash
adb shell input keyevent 22 22 23 4
```

**预期**：与 M2 行为一致。

### 2. 实体手柄

- 蓝牙连接任意手柄（Xbox / PS / Switch Pro 均可）
- 用十字键走完：主页 → 详情 → 启动 → 返回

**预期**：全程无需触屏；`A` 确认、`B` 返回。

### 3. 摇杆

- 轻推摇杆（约 30% 行程）

**预期**：不移动（死区生效）。
- 推到底并按住

**预期**：每 180ms 移动一张，不连跳。

### 4. 热插拔

- 游戏中拔掉手柄再插回

**预期**：提示出现/消失，不崩溃，焦点不丢。

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 无手柄 | 键盘/触屏正常工作 |
| 手柄按键映射异常（Switch Pro A/B 互换） | 按物理位置处理，文档注明 |
| 多个手柄同时连接 | 以第一个为准，其余忽略 |
| 轴抖动（模拟摇杆漂移） | 死区过滤，不产生移动 |

---

## 常见坑

1. **`onGenericMotionEvent` 要返回 true**，否则事件继续传递。
2. **不要用 `KeyEvent.KEYCODE_BUTTON_1`** 等旧常量，用 `BUTTON_A/B`。
3. **`AXIS_Z/RZ` 是右摇杆**，别误当左摇杆。
4. 部分手柄的十字键走 `AXIS_HAT_X/Y` 而非 `KEYCODE_DPAD_*`，两条路径都要支持。

---

## 提交

```
feat(M8): gamepad axis handling, deadzone and hot-plug feedback
```
