# M9 · 动效打磨

| 项 | 值 |
|---|---|
| 依赖 | M5 |
| 预估 | 4 agent 小时 |
| 交付物 | 焦点动画、行滚动动画、详情转场 |
| 验收人 | 仓库所有者 |

---

## 目标

让移动"有质感"但不拖沓：焦点放大、行滚动跟随、详情淡入淡出，**快速连按时不拖影、不排队**。

---

## 规格

| 动效 | 参数 | 备注 |
|---|---|---|
| 焦点放大 | `1.0 → 1.06`，`140ms`，`DecelerateInterpolator` | 时长取主题令牌 `motion.focusMs` |
| 焦点描边 | 透明度 `0 → 1`，同步 | 不要用 `View.setBackground`，会触发重绘 |
| 行滚动 | `180ms`，`Decelerate` | 目标偏移来自 `ensureVisible` |
| 详情进入 | `alpha 0→1`、`scale 0.96→1`、`200ms` | 背景同时压暗 |
| 详情退出 | 反向，`160ms` | 退出后立即可接受输入 |
| 启动游戏 | 无自定义动画 | 交给系统 |

**打断规则**：任何新输入到来时，`ValueAnimator.cancel()` 并把属性直接设到终值，再开始新动画。
不允许动画排队（否则快速连按会"补帧"，像卡住）。

---

## 实施步骤

1. 抽出 `AnimatorSet` 工具类，统一 `cancel + end` 语义。
2. `CardView.setFocused(boolean)` 里跑焦点动画；`onDetachedFromWindow` 取消。
3. `HomeView.ensureVisible` 用 `ValueAnimator` 改 `scrollX/scrollY`，`onLayout` 后 `invalidate`。
4. `DetailOverlay.show/hide` 用 `ViewPropertyAnimator`。
5. 所有动画时长从 `ThemeTokens` 读，不要硬编码。

---

## 验收

### 1. 流畅度

```bash
adb shell dumpsys gfxinfo com.kgs.shell reset
# 快速连续移动 10 秒
adb shell dumpsys gfxinfo com.kgs.shell
```

**预期**：`Janky frames` < 5%。

### 2. 快速输入

```bash
adb shell input keyevent 22 22 22 22 22 22 22 22
```

**预期**：每按一次移动一张，**无补帧、无延迟堆积**，最终停在第 9 张（或行尾）。

### 3. 转场

```bash
adb shell input keyevent 23
adb exec-out screencap -p > docs/shots/m9-detail-in.png
adb shell input keyevent 4
adb exec-out screencap -p > docs/shots/m9-detail-out.png
```

**预期**：无闪白、无跳变；退出后立即响应方向键。

---

## 边界与异常

| 情况 | 期望 |
|---|---|
| 动画进行中旋转屏幕 | 取消动画，不崩溃 |
| 动画进行中进入后台 | `onPause` 取消，回前台状态正确 |
| 低端机掉帧 | 降级为无动画（按 `Build.VERSION` 或帧率自适应，可选） |

---

## 常见坑

1. **不要用 `View.animate()` 链式调用**做可打断动画，`ValueAnimator` 更可控。
2. **`setScaleX` 不会触发父布局重排**，但会影响绘制顺序；必要时 `setZ`/`bringToFront`。
3. 动画里改 `scrollX` 时，**焦点节点的坐标不要跟着动画变**，否则焦点会漂移。

---

## 提交

```
feat(M9): interruptible focus and transition animations
```
