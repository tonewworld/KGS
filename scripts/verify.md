# 验收命令

> 原则：**不接受"看起来对"**。每个功能都要有一条可复现的命令 + 一个可判定的预期。

---

## 0. 环境检查

```bash
adb devices                 # 至少一台 device
adb shell getprop ro.build.version.sdk   # >= 26
```

---

## 1. 安装与启动

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n com.kgs.shell/.ui.MainActivity
```

**预期**：`TotalTime` < 800 ms（冷启动，第二次起算温启动）。

---

## 2. 焦点移动（核心）

```bash
# 右移 3 次
adb shell input keyevent 22 22 22
# 确认
adb shell input keyevent 23
# 返回
adb shell input keyevent 4
```

**预期**：
- 焦点按卡片顺序右移，不停在同一张
- 行尾继续右移时：要么停在最后一张（不越界），要么按设计换行
- 返回后焦点回到进入前那张

**死焦点检查**：在任意位置连按四个方向各 5 次，焦点必须始终可见（不能被滚出屏幕）。

---

## 3. 截图（交给 agent 自查）

```bash
adb exec-out screencap -p > docs/shots/home.png
```

**必拍**：主页、详情页、设置页、空库状态、超长标题、主题切换前后。

---

## 4. 帧率 / 掉帧

```bash
adb shell dumpsys gfxinfo com.kgs.shell reset
# 滚动 10 秒
adb shell dumpsys gfxinfo com.kgs.shell
```

**预期**：`Janky frames` < 5%。

---

## 5. 内存

```bash
adb shell dumpsys meminfo com.kgs.shell | Select-String "TOTAL PSS"
```

**预期**：< 150 MB。

---

## 6. 主题降级（易漏测）

```bash
# 故意破坏一个主题文件后重启
adb shell am force-stop com.kgs.shell
adb shell am start -n com.kgs.shell/.ui.MainActivity
```

**预期**：应用正常启动，使用默认主题，**不崩溃**。

---

## 7. 手柄（无实体手柄时）

```bash
# 完整流程：进详情 → 启动 → 返回
adb shell input keyevent 20 23
adb shell input keyevent 4
```

**预期**：全程无需触屏。真机验收再补一次实体手柄。

---

## 8. 多分辨率

```bash
# 模拟器可用 wm size 切换
adb shell wm size 1080x2400
adb shell wm size 1440x3200
```

**预期**：无遮挡、无错位、卡片比例不失真。
