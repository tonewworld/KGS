# KGS — 焦点优先的 Android 游戏桌面框架

> 本科毕业设计项目 · Java 原生 Android · 2026–2027
>
> 在手机 / 掌机上复现主机式的游戏入口体验：**单一入口、焦点优先、卡片化呈现、外观可配置**。

[工作流程与进度交接](docs/HANDOFF.md) · [毕业设计十阶段交付计划](docs/DELIVERY_PLAN.md)

**M1 至 M3 已实现，待验收。** 桌面从后台扫描结果生成游戏库，支持方向键、手柄按键、触控和自动滚动。当前确认游戏会提示包名，启动游戏安排在 M5。没有游玩记录时隐藏最近游玩行。系统设置入口在空库时也能使用。

[查看桌面配色](docs/design/home-preview.png) · [下载后在浏览器打开交互预览](docs/design/home-preview.html) · [按版本复现与验收](docs/HANDOFF.md#复现步骤与预期结果)

设计预览使用示例数据，可切换 M2 网格、M3 游戏库、最近游玩和空库。实际设备界面以安装的应用为准。

---

## 1. 项目定位

### 做什么

一个 Android 桌面应用（Home / Launcher），点开即进入"游戏主机"形态：

- 横向卡片行呈现已安装游戏，手柄 / 键盘 / 遥控 / 触屏都能完整操作
- 焦点移动有明确的算法模型，不是"随手写个 nextFocusRight"
- 卡片外观由"配方"渲染，可缓存、可复用
- 主题用 JSON 描述设计令牌，运行时可切换，坏配置不崩

### 不做什么（写进论文的"边界"一节）

| 不做 | 原因 |
|---|---|
| 操作系统 | 第三方应用最多做 launcher + 呈现层 |
| 后台保活 / 进程控制 | Android 14 起平台禁止应用影响其他应用的进程生命周期 |
| ROM / 模拟器 / 游戏下载 | 法律风险，且与本课题无关 |
| 商店 / 账号 / 云存档 | 与软件设计主题无关 |
| 厂商 ROM 适配 | 参考项目 60% 的代码量在这里，本课题只做单形态 |

---

## 2. 三个核心机制

| 机制 | 一句话 | 代码位置 |
|---|---|---|
| **焦点导航引擎** | 方向加权的空间邻接选择 + 分组惩罚 + 历史回溯 | `core/focus/` |
| **卡片渲染管线** | 配方（数据）→ 渲染器（绘制）→ 缓存（内存/磁盘） | `core/render/` |
| **配置驱动主题** | JSON 设计令牌 + 降级策略 + 运行时切换 | `core/theme/` |

这三块是论文第 4 章的三节，也是答辩时唯一需要你亲手讲清楚的部分。

> 论文的研究问题、创新点、章节结构与评估指标已锁定在 [`docs/THESIS.md`](docs/THESIS.md)。
> 实现可以调整，**这四样不要随意改**——它们决定了论文能不能自圆其说。

---

## 3. 目录结构

```
KGS/
├─ app/src/main/java/com/kgs/shell/
│  ├─ KgsApp.java
│  ├─ ui/                  # Activity / View / Adapter（Android 依赖）
│  ├─ core/
│  │  ├─ focus/            # 纯 Java，无 android.* 依赖，可 JVM 单测
│  │  ├─ render/           # 卡片配方与渲染接口
│  │  └─ theme/            # 设计令牌与主题加载
│  └─ data/                # 扫描、模型、仓储（Android 依赖）
├─ app/src/main/assets/themes/   # 主题 JSON
├─ app/src/test/           # JVM 单元测试
├─ docs/                   # 架构 / 路线图 / 参考文献
└─ scripts/                # 验收命令
```

**依赖方向：`ui → core → data`，不允许反向。** `core/focus` 不得出现 `import android.*`。

---

## 4. 快速开始

环境：JDK 17、Android SDK（compileSdk 34）、Android Studio Ladybug 或更新。

```bash
# 首次：生成 Gradle wrapper（仓库未提交 wrapper jar）
gradle wrapper --gradle-version 8.7

# 构建
./gradlew :app:assembleDebug

# JVM 单元测试（焦点引擎）
./gradlew :app:testDebugUnitTest

# 安装
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> 仓库里只有 `gradle/wrapper/gradle-wrapper.properties`，没有 `gradle-wrapper.jar`。
> 用 Android Studio 打开工程会自动补全，或执行上面的 `gradle wrapper`。

---

## 5. 进度与 TODO

状态：`✅ 完成` / `🟡 已实现，待验收` / `⬜ 待开始`

| ID | 模块 | 状态 | 验收标准 |
|---|---|---|---|
| M0 | 仓库骨架、构建脚本、核心接口 | ✅ | 工程可打开，`testDebugUnitTest` 通过 |
| M1 | [数据层：扫描、分类、缓存、隐藏](docs/tasks/M1-data-layer.md) | 🟡 已实现，待验收 | 后台扫描，游戏优先，隐藏与恢复不重扫，重启后保留选择 |
| M2 | [焦点引擎接入 UI](docs/tasks/M2-focus-wiring.md) | 🟡 已实现，待验收 | 四向移动无死焦点；行尾不越界；`adb input keyevent` 可验证 |
| M3 | [主页行布局](docs/tasks/M3-home-layout.md) | 🟡 已实现，待验收 | 横向行、行内滚动、行间切换、焦点自动滚入视野 |
| M4 | 卡片渲染管线 + 缓存 | ⬜ | 圆角/阴影/角标；200 项滚动掉帧 < 5% |
| M5 | 详情页 + 启动 + 焦点恢复 | ⬜ | 返回后焦点回到原卡片，不是第一张 |
| M6 | 主题系统 | ⬜ | 两套主题运行时切换；删除必填字段不崩，走默认值 |
| M7 | 设置页 | ⬜ | 排序、隐藏、主题选择 |
| M8 | 手柄适配 | ⬜ | 全流程仅用 `keyevent 19/20/21/22/23/4` 可操作 |
| M9 | 动效打磨 | ⬜ | 聚焦放大、进入详情、返回动画连贯 |
| M10 | 性能与度量 | ⬜ | 冷启动、帧率、焦点单步耗时数据表 |
| M11 | 文档与素材 | ⬜ | 架构图、截图、演示脚本、README 更新 |

详细拆分与每日验收见 [`docs/ROADMAP.md`](docs/ROADMAP.md)。

**每个任务的可执行任务书在 [`docs/tasks/`](docs/tasks/README.md)**——领活时整篇贴给 agent，不要只给标题。

---

## 6. 验收方式

不靠"看起来对"，靠命令和截图：

```bash
# 焦点：右移 3 次、确认、返回
adb shell input keyevent 22 22 22 23 4

# 帧率
adb shell dumpsys gfxinfo com.kgs.shell framestats

# 截图（交给 agent 自查 UI）
adb exec-out screencap -p > shot.png
```

完整清单见 [`scripts/verify.md`](scripts/verify.md)。

---

## 7. 参考文献（外文）

完整列表、摘要与"对应论文哪一章"见 [`docs/REFERENCES.md`](docs/REFERENCES.md)。以下是必读的 8 篇：

| # | 文献 | 用途 |
|---|---|---|
| 1 | Microsoft. *Designing for Xbox and TV*（10-foot experience） | 第 2 章：主机 UI 的基本约束 |
| 2 | W3C. *CSS Spatial Navigation Level 1* (WD, 2019) | 第 4 章：焦点算法的标准依据 |
| 3 | Android Developers. *Navigation on TV* | 第 4 章：D-pad 导航的工程规范 |
| 4 | Xie, Wu, Xue. *Evaluation of the Layout of Home Game Console Interface Elements Based on Aesthetic Calculation*. AHFE 2021 | 第 2 章：主机首页布局的量化评估 |
| 5 | *Comparison of Xbox One and Steam Joystick-based OS UI using KLM-GOMS*. JGGAG | 第 5 章：可用性实验的方法模板 |
| 6 | Böhmer & Krüger. *Gaming the Android OS for Improving the Design of Smartphone Launchers*. 2013 | 第 2 章：launcher 研究脉络 |
| 7 | Parnas. *On the Criteria To Be Used in Decomposing Systems into Modules*. CACM, 1972 | 第 3 章：模块划分的理论依据 |
| 8 | Chidamber & Kemerer. *A Metrics Suite for Object Oriented Design*. IEEE TSE, 1994 | 第 5 章：扩展性度量（CBO/RFC/LCOM） |

---

## 8. 参考项目与声明

本项目在**架构思路上**参考了以下开源项目，**未复制其代码**：

- [aerial-tv](https://github.com/pengchujin/aerial-tv)（Kotlin, MIT）——Tile 渲染管线、LayoutStore、默认桌面角色的维持方式
- [iiSU](https://github.com/iisu-network/iiSU)（未标注协议）——掌机形态的视觉语言，仅作设计参考
- [Daijishou](https://github.com/magneticchen/Daijishou)（Kotlin）——游戏库的数据模型

> KGS 是独立实现，语言、架构、数据模型均不同。论文中需附"复用清单 / 自研清单"对照表。

---

## 9. 许可

毕业设计项目，暂未选择开源协议。若后续开源，建议 MIT。
