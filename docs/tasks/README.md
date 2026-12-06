# 任务书索引

每个文件是一个**可独立交付**的任务。按依赖顺序领活，一次一个，完成后按 `AGENTS.md` 的 DoD 交证据。

## 任务清单

| ID | 任务 | 依赖 | 预估 | 文件 |
|---|---|---|---|---|
| M1 | 数据层：扫描、缓存、隐藏 | M0 | 4h | [M1-data-layer.md](M1-data-layer.md) |
| M2 | 焦点引擎接入 UI | M1 | 6h | [M2-focus-wiring.md](M2-focus-wiring.md) |
| M3 | 主页行布局与滚动 | M2 | 5h | [M3-home-layout.md](M3-home-layout.md) |
| M4 | 卡片渲染管线与缓存 | M3 | 6h | [M4-tile-pipeline.md](M4-tile-pipeline.md) |
| M5 | 详情页、启动、焦点恢复 | M4 | 4h | [M5-detail-launch.md](M5-detail-launch.md) |
| M6 | 主题系统与降级 | M4 | 6h | [M6-theme-system.md](M6-theme-system.md) |
| M7 | 设置页 | M6 | 2h | [M7-settings.md](M7-settings.md) |
| M8 | 手柄与输入适配 | M2 | 2h | [M8-gamepad.md](M8-gamepad.md) |
| M9 | 动效打磨 | M5 | 4h | [M9-motion.md](M9-motion.md) |
| M10 | 性能度量与数据表 | M9 | 3h | [M10-perf-metrics.md](M10-perf-metrics.md) |
| M11 | 文档、截图、演示脚本 | M10 | 3h | [M11-docs-demo.md](M11-docs-demo.md) |
| E | 扩展：搜索 / 主机模式 / 待机屏 / 导入 | M7 | 视情况 | [E-extensions.md](E-extensions.md) |

## 依赖图

```
M1 ──┬──> M2 ──> M3 ──> M4 ──┬──> M5 ──> M9 ──> M10 ──> M11
     │            │          │
     │            └──────────┴──> M6 ──> M7
     └──> (M2) ──> M8                 └──> E
```

- **关键路径**：M1 → M2 → M3 → M4 → M5 → M9 → M10 → M11
- M6（主题）可以在 M4 之后与 M5 并行
- M8（手柄）可以在 M2 之后任意时刻插入，成本低
- M7（设置）必须等 M6，因为它要切换主题

## 通用 DoD（每个任务都要满足）

1. `./gradlew :app:assembleDebug` 通过
2. `./gradlew :app:testDebugUnitTest` 通过；改动 `core/focus` 必须新增用例
3. UI 任务附截图（`docs/shots/`）
4. 交互任务附 adb 命令 + 预期结果
5. 更新 `README.md` 的 TODO 勾选
6. 提交信息 `feat(Mx): <一句话>`

## 领取任务时的模板回复

```
领取 M2。前置 M1 已验收（commit <sha>）。
计划改动：ui/home/HomeView.java、ui/input/InputRouter.java、ui/MainActivity.java
预计耗时：6h
验收命令：adb shell input keyevent 22 22 23 4
```

## 任务书使用方式

1. 把对应 `.md` 文件**整篇**贴给 agent，不要只贴标题
2. agent 完成后，按"验收"一节逐条跑命令，**不看它说"已完成"**
3. 任一条不通过，退回并附上失败的输出
4. 通过后在 `README.md` 勾选，并 `git tag m2-done`
