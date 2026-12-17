# AGENTS.md — 实施规范

> 你是 KGS 项目的实现 agent。仓库所有者负责方向与验收；你负责写代码、跑测试、提供证据。
> **先读完本文件再动手。** 接手时请核对[工作流程与进度交接](docs/HANDOFF.md)，阶段安排见[十阶段交付计划](docs/DELIVERY_PLAN.md)。

---

## 1. 硬约束（违反即返工）

| # | 约束 | 原因 |
|---|---|---|
| 1 | 语言 **Java 17**。`app` 模块不得出现 `.kt` 文件（构建脚本 `.kts` 例外） | 指导老师要求原生 Java |
| 2 | `core/focus` 包**不得** `import android.*` | 必须能在 JVM 上跑单测 |
| 3 | 不引入 Compose、Hilt/Koin、RxJava、协程、Retrofit | 依赖越少，构建越稳 |
| 4 | 不复制 aerial-tv / iiSU 的代码 | 协议与学术诚信 |
| 5 | 不申请 `QUERY_ALL_PACKAGES`、`MANAGE_EXTERNAL_STORAGE`、`SYSTEM_ALERT_WINDOW` | 最小权限，论文要写边界 |
| 6 | 一次只做一个模块（M1–M11），提交信息 `feat(M3): ...` | 便于回滚与验收 |

---

## 2. 完成定义（DoD）

一个任务只有同时满足以下五条才算完成：

1. `./gradlew :app:assembleDebug` 通过
2. `./gradlew :app:testDebugUnitTest` 通过（改动焦点逻辑必须新增测试）
3. UI 任务：附 `adb exec-out screencap -p` 截图（放到 `docs/shots/` 或 PR 描述）
4. 交互任务：附**可复现的 adb 命令 + 预期结果**
5. 更新 `README.md` 的 TODO 勾选状态

**不允许**只回复"已完成"而不给命令与截图。

---

## 3. 构建与验证

```bash
gradle wrapper --gradle-version 8.7   # 仅首次
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.kgs.shell/.ui.MainActivity
```

模拟器没有手柄时，用 keyevent 代替：

```bash
adb shell input keyevent 19   # DPAD_UP
adb shell input keyevent 20   # DPAD_DOWN
adb shell input keyevent 21   # DPAD_LEFT
adb shell input keyevent 22   # DPAD_RIGHT
adb shell input keyevent 23   # DPAD_CENTER / ENTER
adb shell input keyevent 4    # BACK
```

---

## 4. 代码约定

- 缩进 4 空格，行宽 120，UTF-8，LF
- 类名 PascalCase，常量 UPPER_SNAKE，资源 `kgs_` 前缀
- **注释用英文**，文档用中文
- 公共 API 写 Javadoc，说明"为什么"而不是"是什么"
- 不做提前抽象：三个相似实现出现之前，不要引入接口

### 禁止的写法

```java
// ❌ 把 View 塞进 core 层
public class FocusEngine { void attach(View v) {...} }

// ✅ core 只认数据
public class FocusEngine { void addNode(FocusNode n) {...} }
```

---

## 5. 已知的坑（踩过就别再踩）

| 坑 | 处理 |
|---|---|
| RecyclerView 复用导致焦点错位 | 焦点变化必须 `notifyItemChanged(pos)`，并在 `onBindViewHolder` 里按 `isFocused` 重绘 |
| 开新 Activity 做详情页导致返回栈混乱 | 单 Activity + View 切换；焦点恢复用 `FocusEngine.restore()` |
| 沉浸式用旧 API | 用 `WindowInsetsController`，不要 `SYSTEM_UI_FLAG_*` |
| 主题 JSON 解析异常导致启动崩溃 | `ThemeLoader` 已做 `catch`，任何新增解析路径都要保持"降级不崩" |
| 在 `getView` 里做耗时操作 | 扫描放到 `ExecutorService`，主线程只接收结果 |
| 用 `QUERY_ALL_PACKAGES` 图省事 | 已用 `<queries>` 声明，保持现状 |

---

## 6. 任务顺序

严格按 `docs/ROADMAP.md` 的 D1–D5 执行。**不要跳步**：M2（焦点）没通过验收，不要开始 M4（渲染）。

每个任务开始前，先读对应的 `docs/ARCHITECTURE.md` 小节；结束后，在 PR 里贴验收命令的输出。

---

## 7. 遇到不确定时

- 优先保持现有接口不变，在实现里加 `// TODO(Mx):` 并说明原因
- 不要为了"跑通"而删除测试或放宽断言
- 需要新增依赖时，先说明理由，等仓库所有者确认
