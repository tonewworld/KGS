# M11 · 文档、截图、演示脚本

| 项 | 值 |
|---|---|
| 依赖 | M10 |
| 预估 | 3 agent 小时 |
| 交付物 | 截图全套、架构图、演示脚本、README 收尾 |
| 验收人 | 仓库所有者 |

---

## 目标

让一个没见过这个项目的人，**照着 README 就能跑起来、照着脚本就能演示**。

---

## 交付物

```
docs/shots/*.png            全套截图
docs/DEMO.md                3 分钟演示脚本
docs/ARCHITECTURE.md        补一张最终架构图（Mermaid 或 PNG）
README.md                   更新截图、状态、验收结果
docs/metrics.md             最终数据（来自 M10）
```

---

## 截图清单

| 文件名 | 内容 |
|---|---|
| `home-default.png` | 主页默认态 |
| `home-focus-row2.png` | 焦点在第二行 |
| `detail-game.png` | 详情页 |
| `settings.png` | 设置页 |
| `theme-dark.png` / `theme-neon.png` | 两套主题对比 |
| `empty-library.png` | 空库状态 |
| `long-title.png` | 超长标题截断 |

要求：同一分辨率、同一亮度、无通知栏干扰（沉浸模式）。

---

## 演示脚本（DEMO.md）

| 时间 | 动作 | 讲解点 |
|---|---|---|
| 0:00 | 启动 App | "单一入口，进入即主机形态" |
| 0:15 | 手柄右移 3 张 | "焦点不是 nextFocusRight，是带方向权重的空间选择" |
| 0:35 | 下移到第二行 | "跨行有惩罚，所以落在同列" |
| 0:50 | 进入详情 → 启动 | "会话链路：卡片 → 详情 → 应用" |
| 1:10 | 返回 | "焦点回到原卡片，不回到第一张" |
| 1:30 | 设置 → 换主题 | "改 JSON 即换肤，不重新打包" |
| 1:50 | 故意选坏主题 | "非法主题降级，不崩溃" |
| 2:10 | 展示 metrics 表 | "这是代价：扩展性不是免费的" |

---

## 验收

1. 按 `DEMO.md` 完整走一遍，**不卡壳、不崩溃**
2. 换一个人（同学）照 README 从零跑通
3. README 的 TODO 全部勾选或明确标注"未完成及原因"

---

## 提交

```
docs(M11): screenshots, demo script and final README
```
