# M10 · 性能度量与数据表

| 项 | 值 |
|---|---|
| 依赖 | M9 |
| 预估 | 3 agent 小时 |
| 交付物 | `docs/metrics.md`、`scripts/collect-metrics.ps1`、焦点耗时埋点 |
| 验收人 | 仓库所有者 |

---

## 目标

产出论文第 5 章要用的**真实数据**，而不是"感觉挺快"。

---

## 指标与采集

| 指标 | 命令 | 目标 |
|---|---|---|
| 冷启动 | `adb shell am start -W -n com.kgs.shell/.ui.MainActivity` | `TotalTime` < 800ms |
| 温启动 | 同上，第二次 | < 300ms |
| 掉帧 | `dumpsys gfxinfo` 的 `Janky frames` | < 5% |
| 90 分位帧耗时 | 同上 `90th percentile` | < 16ms |
| 内存 PSS | `dumpsys meminfo` | < 150MB |
| 焦点单步 | 代码埋点（`System.nanoTime`） | < 16ms |
| 单卡渲染 | 基准循环 100 次取均值 | < 4ms |

---

## 实施步骤

1. 在 `HomeView` 里埋点：`onMove` 开始到 `invalidate` 完成，记录耗时到环形缓冲。
2. 加一个 debug 入口（长按设置卡片 3 秒）把统计打到 `logcat`：`perf: focus avg=… p90=… max=…`。
3. 写 `scripts/collect-metrics.ps1`：
   - 启动 5 次取冷启动中位数
   - 跑 15 秒连续移动，抓 `gfxinfo`
   - 抓 `meminfo`
   - 输出 Markdown 表格到 `docs/metrics.md`
4. 表格至少包含：机型、Android 版本、三项启动时间、掉帧率、PSS、焦点 p90。

---

## 验收

```powershell
powershell -File scripts/collect-metrics.ps1
```

**预期**：`docs/metrics.md` 生成，数值非空，且与手工跑一次的量级一致。

**数据合理性检查**：

- 冷启动若 > 2s，先查是否在主线程做了扫描
- 掉帧若 > 15%，先查是否每帧都在解码图标
- PSS 若 > 250MB，先查 Bitmap 是否按原尺寸缓存

---

## 边界

- 至少测 **2 台设备**（或 1 台真机 + 1 个模拟器不同分辨率），否则数据没有说服力。
- 每项指标跑 3 次取中位数，单次数据不写进论文。
- 记录测试条件：亮度、是否充电、后台应用数量。

---

## 提交

```
feat(M10): performance instrumentation and metrics report
```
