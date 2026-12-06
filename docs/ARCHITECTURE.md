# 架构设计

> 这份文档是论文第 3、4 章的素材来源。改动架构前先改这里。

---

## 1. 分层与依赖规则

```
┌──────────────────────────────────────────────────────┐
│  ui/        MainActivity · HomeView · Detail · Settings │  Android Views
├──────────────────────────────────────────────────────┤
│  core/focus   FocusNode · FocusEngine                  │  纯 Java，可 JVM 单测
│  core/render  TileRecipe · TileRenderer · TileCache    │
│  core/theme   ThemeTokens · ThemeLoader                │
├──────────────────────────────────────────────────────┤
│  data/      GameItem · AppScanner · GameRepository     │
└──────────────────────────────────────────────────────┘
             依赖只向下：ui → core → data
```

**规则**

1. `core/focus` 不允许 `import android.*`。它有且只有一个职责：给定一组矩形和方向，算出下一个焦点。
2. `core/render` 允许依赖 `android.graphics`，但不允许持有 View 引用——渲染器是纯函数。
3. `data` 允许依赖 `Context` / `PackageManager`，但不允许依赖 UI。
4. `ui` 是唯一知道"屏幕上有什么"的层。

**为什么这样切**（Parnas, 1972）：模块边界应沿"最可能变化的东西"划分。

| 变化的东西 | 被隔离在 |
|---|---|
| 卡片长什么样 | `core/render` |
| 主题颜色/圆角 | `assets/themes/*.json` |
| 焦点怎么走 | `core/focus` |
| 游戏从哪来 | `data` |

新增一套主题不需要改 Java；新增一种卡片样式不需要改焦点；新增一个数据源不需要改 UI。

---

## 2. 焦点模型

### 2.1 输入归一化

所有输入先被压成"方向 + 确认/返回"，再交给引擎：

| 物理输入 | 归一化结果 |
|---|---|
| 十字键 / 左摇杆（过死区后量化） | `FocusDirection.UP/DOWN/LEFT/RIGHT` |
| A / Enter / 触屏点击 | `confirm` |
| B / Back | `back` |
| 触屏滑动 | 可选：映射为方向 |

摇杆的**重复速率、加速度、死区**属于输入层（`ui/input`），不进引擎。这样引擎保持纯函数，可测。

### 2.2 选择算法

```text
move(dir):
  from = current
  candidates = { n | n ∈ nodes, n ≠ from, inHalfPlane(from, n, dir) }
  if candidates empty: return false

  for n in candidates:
      primary    = |Δ| along dir          // 主方向距离
      orthogonal = |Δ| perpendicular      // 侧向偏移
      score(n)   = primary
                 + ORTHOGONAL_WEIGHT × orthogonal
                 + (n.group ≠ from.group ? GROUP_PENALTY : 0)

  return min(score), ties broken by node id
```

参数（`FocusEngine` 中的常量）：

| 常量 | 值 | 作用 |
|---|---|---|
| `EPSILON` | 1.0 | 半平面判定的容差，避免同列节点互斥 |
| `ORTHOGONAL_WEIGHT` | 2.0 | >1 时"正前方"优于"斜前方" |
| `GROUP_PENALTY` | 12.0 | 跨行/跨容器移动的额外代价 |

**为什么加分组惩罚**：没有它，从第一行最右侧按"下"可能跳到第二行的中间某个卡片，因为斜向距离更短。加上惩罚后，优先留在同一列，符合主机 UI 的"列对齐"直觉。

**平局处理**：按 `id` 字典序，保证同一输入序列永远得到同一结果。这是可复现实验的前提。

### 2.3 焦点记忆

`FocusEngine.history` 是一个深度 32 的栈：

- 每次 `move` 成功 → 压入旧焦点
- `restore()` → 弹栈，跳过已不存在的节点

用途：从详情页返回主页时，焦点回到**进入前那张卡片**，而不是第一张。

### 2.4 待验证的调参

以下问题留给实验章节回答，不要凭感觉定：

- `ORTHOGONAL_WEIGHT` 取 1.5 / 2.0 / 3.0 时，斜向误触率如何变化？
- 网格 vs 单行，`GROUP_PENALTY` 是否需要不同取值？
- 行内滚动与焦点跟随：焦点到达行尾时，是滚动还是换行？

---

## 3. 卡片渲染管线

```
TileRecipe ──► TileRenderer ──► Bitmap ──► TileCache
  (数据)          (绘制)          (产物)      (内存 + 磁盘)
```

### 3.1 三段式

| 阶段 | 输入 | 输出 | 约束 |
|---|---|---|---|
| 配方 | 游戏元数据 + 主题令牌 | `TileRecipe` | 不含 Android 类型（除颜色 int） |
| 渲染 | recipe + 目标尺寸 | `Bitmap` | **纯函数**：同样输入必得同样输出 |
| 缓存 | recipe 的稳定 key | 复用 Bitmap | 内存 LRU + 磁盘 |

### 3.2 缓存 key

必须是 recipe 的**内容哈希**，不能是对象地址：

```text
key = sha1(id | kind | title | accent | radius | elevation | badge | progress | extras)
```

渲染器/主题变化时要主动失效（版本号拼进 key）。

### 3.3 为什么要"配方"这一层

- 卡片外观可以**离线生成**，在列表滚动前就准备好
- 同一张卡在主页、详情页、搜索结果里复用同一个 Bitmap
- 视觉回归可测：给定 recipe，断言 Bitmap 的像素哈希

---

## 4. 主题系统

### 4.1 文件格式

`app/src/main/assets/themes/<name>.json`，扁平字符串键值：

```json
{
  "color.bg": "#0B0D10",
  "color.accent": "#5AC8FA",
  "dim.cardRadius": "18",
  "motion.focusMs": "140"
}
```

### 4.2 兼容策略（这是论文的一个设计点）

| 情况 | 行为 |
|---|---|
| 主题缺少某个键 | 回退到 `ThemeTokens.darkDefault()` |
| 值格式错误（`"#ZZZ"`） | `parseColor` 返回 fallback，不抛异常 |
| 出现未知键 | 保留，不报错（向前兼容） |
| 整个文件坏掉 | `ThemeLoader.load` 捕获异常，返回默认主题 |
| 主题版本升级 | 键名不变则自动兼容；改名需在 loader 里加别名表 |

**原则：主题是用户可编辑的输入，任何非法输入都只能降级，不能崩溃。**

---

## 5. 数据流

```
AppScanner.scanInstalled()        // 后台线程，PackageManager
        │ List<GameItem>
        ▼
GameRepository                    // 缓存 + 隐藏/排序覆盖
        │
        ▼
HomeViewModel                     // 分组、排序、生成 TileRecipe
        │
        ▼
HomeView / Adapter                // 绑定 + FocusEngine.setNodes()
```

### 5.1 游戏分类

`ApplicationInfo.CATEGORY_GAME` 只有少数应用声明，因此分类是**启发式**：

1. `category == CATEGORY_GAME` → 是
2. 包名前缀命中已知游戏发行商 → 是
3. 名称包含"游戏" → 是
4. 其余 → 否

这个启发式的准确率**必须度量**（人工标注 100 个应用作为 ground truth），写进论文第 5 章。

---

## 6. 扩展点

| 想加什么 | 改哪里 | 不需要改 |
|---|---|---|
| 新主题 | `assets/themes/*.json` | 任何 Java |
| 新卡片样式 | 新增 `TileRenderer` 实现 | 焦点引擎、数据层 |
| 新数据源（本地 APK） | 新增 `GameSource` 实现 | UI、渲染 |
| 新输入（遥控器） | `ui/input` 增加映射 | 焦点引擎 |
| 新页面 | 新增 View + 注册到导航 | 核心层 |

**验收扩展性的方法**：记录"新增一项需要改几个文件、多少行、多久"，与单体硬编码版对照。这是论文第 5 章的核心数据。

---

## 7. 性能预算

| 指标 | 目标 | 测量方式 |
|---|---|---|
| 冷启动到首帧 | < 800 ms | `adb shell am start -W` |
| 焦点单步响应 | < 16 ms | 帧耗时 + 手写计时 |
| 卡片渲染（单张） | < 4 ms | 基准测试 |
| 1000 项滚动 | 掉帧 < 5% | `dumpsys gfxinfo` |
| 内存（PSS） | < 150 MB | `dumpsys meminfo` |

超过预算时，先怀疑：主线程扫描、Bitmap 未复用、`onBindViewHolder` 里做布局。
