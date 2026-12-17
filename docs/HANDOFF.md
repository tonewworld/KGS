# KGS 工作流程与进度交接

更新于 2026-12-17。接手时先看本页，再用远端提交记录核对进度。下一位维护者完成工作后，请更新本页开头的状态、文末的交接记录和 README 进度表。

## 1. 现在接到哪一步

| 项目 | 当前状态 |
|---|---|
| 仓库 | [tonewworld/KGS](https://github.com/tonewworld/KGS)，默认分支 `main`。本机检出路径为 `/Users/KGS`，其他机器使用各自的仓库根目录 |
| 最新功能提交 | [a595c5d](https://github.com/tonewworld/KGS/commit/a595c5da7cb8f4cd45f63905972436b93ed7c833) 主页分组和滚动。[daab850](https://github.com/tonewworld/KGS/commit/daab8508e465637a12f642374058574a050cb7a9) 保留可单独检出的 M2 两行网格。两个功能版本均已推送 |
| 已有基础 | M0 工程与焦点算法。M1 游戏库、M2 焦点接入、M3 主页均已实现，**待负责人验收**。M4 至 M11 待开发 |
| 本轮范围 | 开发 M2、M3，更新视觉设计与交接资料。仅检查 Java 语法、XML、资源引用和 Git 差异。按负责人安排，未安装 Android SDK，未构建 APK，未运行单元测试或设备测试，暂无设备截图和性能数据 |
| 论文进度 | 已整理任务书、[十阶段计划及 SUC001、SUC002 示例](DELIVERY_PLAN.md)。V01 至 V03 有对应代码，V01 至 V10 的论文正文和送审记录仍待后续整理 |
| 下一步 | 接收 M1 至 M3 验收结果，按复现条件处理问题。按仓库顺序，M2 焦点验收通过后再开始 [M4 卡片渲染与缓存](tasks/M4-tile-pipeline.md) |

**本轮没有正在修改的模块。** 若其他人已接手，请先核对远端最新记录和协作分工，避免两人同时改动同一组文件。

## 2. 接手与同步

1. 阅读 [AGENTS.md](../AGENTS.md)、[README 进度表](../README.md)、[任务索引](tasks/README.md)。按[路线图](ROADMAP.md)确认依赖，再读所选模块的任务书及[架构设计](ARCHITECTURE.md)对应章节。
2. 在仓库根目录核对分支、未提交改动、远程地址和本地与远端的差异。

```bash
git remote get-url origin
git status --short --branch
git fetch origin
git log -5 --oneline --decorate origin/main
git log --oneline --left-right HEAD...origin/main
```

3. 仅在本地 `main` 干净且没有分叉时，用 `git merge --ff-only origin/main` 同步。若已有其他人的改动，先确认归属。保留本地工作，避免强制重置或覆盖远端历史。
4. 约定本轮模块、负责人、起点提交号和交付范围。多人同时开发时各用独立分支，合并前复查共享文件，尤其是 `MainActivity`、`README.md` 和本页。不要提交登录凭证或其他人的本地配置。
5. 若需要推送，确认当前 Git 账号对该仓库有写权限，检查提交者邮箱是否适合公开。不同机器分别登录，文档不保存认证信息。若已用 GitHub CLI 登录但 Git 未关联该账号，可先用 `gh auth status` 核对账号，再用 `git -c credential.helper= -c 'credential.helper=!gh auth git-credential' push origin main` 仅为本次推送指定凭据助手。

## 3. M1 实现索引

| 入口 | 已实现的行为 | 接入时注意 |
|---|---|---|
| [KgsApp](../app/src/main/java/com/kgs/shell/KgsApp.java) | 创建进程级共享仓储，启动时调用 `refreshAsync()` | 启动不会等待扫描。首帧可能拿到空快照 |
| [AppScanner](../app/src/main/java/com/kgs/shell/data/AppScanner.java) | 查询启动入口，排除自身和重复包，按类别、包名和名称识别游戏 | 游戏优先，组内按中文名称和包名排序。分类准确率待人工标注 |
| [DefaultGameRepository](../app/src/main/java/com/kgs/shell/data/DefaultGameRepository.java) | 单线程串行扫描和偏好读写，扫描异常保留旧缓存 | `getCached()` 只读内存。`refresh()` 在主线程会抛异常。不要在 UI 线程等待 Future |
| [GameLibraryCache](../app/src/main/java/com/kgs/shell/data/GameLibraryCache.java) | 保留全量和可见快照，隐藏或恢复时重算可见项，保留原顺序 | 首次偏好载入时优先采用用户刚作出的选择。快照只读，更新后需重新获取 |
| [HiddenFilterTest](../app/src/test/java/com/kgs/shell/data/HiddenFilterTest.java) | 六个纯 Java 用例，覆盖空库、隐藏恢复、扫描中变更、重载、启动冲突、快照隔离 | 仅已编写。模拟重载不能替代实际设备的持久化验证 |

隐藏集合保存在 `kgs_prefs` 的 `hidden_packages` 字段中。选择会立刻影响内存，偏好在后台写入。若写入前终止进程，最后一次变化可能尚未保存。后续 M7 应沿用这份名单。

## 4. 验收和下一模块

**M1 验收入口**　[操作命令、预期结果与边界情况](tasks/M1-data-layer.md#验收)。验收环境需准备 JDK 17、Android SDK 34。仓库只有 wrapper 配置，缺少脚本和 JAR 时先用 Gradle 8.7 生成。以下命令留给后续验收，本次未执行。

```bash
gradle wrapper --gradle-version 8.7
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -S -W -n com.kgs.shell/.ui.MainActivity
adb logcat -d -s KGS:I
```

- [ ] 构建和单元测试通过，保存结果。检查启动后出现 `scan: launchable=NN, games=MM, visible=VV`。首次扫描异步完成，日志要与当前进程对应。
- [ ] 核对已隐藏项在重启后仍不可见，恢复后回到原位置。隐藏和取消隐藏均不引起重扫。
- [ ] 核对空库、重复刷新、扫描失败保留旧值，确认包查询与偏好读写均在后台。
- [ ] 记录测试版本、设备和问题，验收通过后同步 README、本页和任务书状态。涉及功能修改时另作修复提交。

### M2、M3 代码与交互

| 入口 | 接手时要保留的行为 |
|---|---|
| [InputRouter](../app/src/main/java/com/kgs/shell/ui/input/InputRouter.java) 与 [MainActivity](../app/src/main/java/com/kgs/shell/ui/MainActivity.java) | 先拦截方向、确认、返回。方向长按按 90 ms 节流，单次按键不丢弃。确认游戏提示包名并写日志，M5 再接详情和启动。设置卡暂时进入 Android 系统设置，KGS 内置设置在 M7，摇杆在 M8 |
| [HomeRowBuilder](../app/src/main/java/com/kgs/shell/ui/home/HomeRowBuilder.java) | 启动扫描后通过仓储工作线程的 `readAsync` 读取可见快照，回到前台后重扫。仅显示游戏，按中文名称、包名排序。最近游玩只取时间戳大于零的前八项。当前扫描器的时间戳为零，正常不显示最近游玩行 |
| [RowFocus](../app/src/main/java/com/kgs/shell/ui/home/RowFocus.java) 与 [HomeView](../app/src/main/java/com/kgs/shell/ui/home/HomeView.java) | 节点按行和包名区分。左右限定在行内，上下只走相邻行，经过短行保留原列。每行记横向偏移，纵向偏移共享。180 ms 减速滚动，快速输入时结束旧动画并直接定位。触控点击确认，滑动切换焦点 |
| [CardView](../app/src/main/java/com/kgs/shell/ui/home/CardView.java) 与 [资源目录](../app/src/main/res/drawable) | 按负责人最新偏好，保留深蓝渐变、低饱和纯色卡片和线条图标，不加插画背景与封面。选中项放大至 1.05 倍，描边为薄荷色。设备图标按可见范围异步读取，失败时保留矢量图标。M4 继续保持这套外观 |
| [分组用例](../app/src/test/java/com/kgs/shell/ui/home/HomeRowBuilderTest.java) 与 [跨行用例](../app/src/test/java/com/kgs/shell/ui/home/RowFocusTest.java) | 覆盖排序、去重、空库、最近游玩上限、短行返回、边界和刷新。已编写，待运行 |

[桌面配色图](design/home-preview.png)和[离线交互预览](design/home-preview.html)使用示例名称、时间、电量和图标。用浏览器打开本地 HTML，可切换网格、游戏库、最近游玩和空库。论文中的设备运行证据应在验收时另行采集，保存到 `docs/shots/`。

### 复现步骤与预期结果

先在对应代码版本按本节开头的命令构建、安装和冷启动。以下按键序列分别从首张卡开始。M2 的两行网格只在 `daab850` 中，M3 的 `main` 使用实际扫描数据。详细条目见 [M2 验收](tasks/M2-focus-wiring.md#验收) 和 [M3 验收](tasks/M3-home-layout.md#验收)。

```bash
# M2，从第 1 行第 1 张移动到第 2 行第 4 张
adb shell input keyevent 22 22 22 20
adb shell input keyevent 23
adb logcat -d -s KGS
adb exec-out screencap -p > docs/shots/m2-down.png

# M3，准备至少 8 款可识别游戏，从游戏库第 1 张右移 7 次
adb shell input keyevent 22 22 22 22 22 22 22
adb exec-out screencap -p > docs/shots/m3-row-scroll.png
adb shell input keyevent 20 19
adb shell input keyevent 23
adb logcat -d -s KGS
adb exec-out screencap -p > docs/shots/m3-return.png
```

- M2 预期只有一张卡片高亮，确认提示 `preview.game11`。继续按下仍停在第二行。
- M3 预期在窄于一整行的窗口中自动滚动，第八张卡片完整可见。下移到系统设置再上移，回到第八张。日志中的 `rows` 数量应与设备相符，`activate` 对应真实包名。
- 未识别到游戏时应看到空库提示和系统设置。验证首次扫描失败时的提示、安装游戏后返回、触控滑动、屏幕旋转、长按边界以及从设置返回。记录机型、系统、构建版本和实际结果。

## 5. 每轮开发、提交和交接

1. **核实范围。** 一次处理一个模块，使用 Java 17。保持 `core/focus` 独立于 Android，沿用清单中的启动入口查询，无需全量包可见权限。遵循仓库现有依赖和目录约定。
2. **实现和记录。** 将功能、适用的用例及验收方法一起维护。正常按 [AGENTS.md](../AGENTS.md) 和 [验收脚本](../scripts/verify.md) 执行。负责人另行安排验收时，区分“已实现，待验收”和“已验收”，记录哪些命令尚未执行。
3. **按模块推送。** 只暂存本轮文件。检查 `git diff --cached --stat` 和 `git diff --cached --check`，再审阅实际差异。功能提交使用 `feat(M2): ...` 这样的模块编号。推送前再获取远端状态，若已分叉，先核对并整合。独立分支上按协作分工提交合并请求。
4. **确认远端。** 在约定的主分支直推流程中执行下列命令。比较本地提交与远端分支，记录实际推送的提交链接。验收前不打完成标签。

```bash
git push origin main
git rev-parse main
git ls-remote origin refs/heads/main
git status --short --branch
```

5. **同步进度。** 把功能提交号写入本页和相关阶段记录，补充尚未解决的问题、下一项任务和交接人，单独提交并推送文档。记录最新功能提交即可，文档提交号从 Git 历史查询。
6. **归档论文素材。** 按[十阶段计划](DELIVERY_PLAN.md)和[论文框架](THESIS.md)标明对应章节、用例编号、图表与原始数据。程序可以提前完成，论文可以后续集中编写。只写实测结果，未审阅的版本保留空白反馈栏。个人信息、完整参考附件和导师批注不进入公开仓库。

## 6. 交接记录

| 日期 | 模块及版本 | 变更与提交 | 验收状态 | 下一项 |
|---|---|---|---|---|
| 2026-12-17 | M0 | 继承 [da32a64](https://github.com/tonewworld/KGS/commit/da32a6448288ea9b725711141f328303d82b9d75) 骨架、任务书及论文框架 | 沿用仓库状态，本轮未复测 | M1 |
| 2026-12-17 | M1 / V01 素材 | [9122a3c](https://github.com/tonewworld/KGS/commit/9122a3c8aebf7bd18122f77ba6c3bbeea357e03a) 后台扫描、缓存、隐藏、六个用例和验收步骤 | 已推送，构建及测试待负责人安排 | 补 M1 验收记录 |
| 2026-12-17 | M2 / V02 素材 | [daab850](https://github.com/tonewworld/KGS/commit/daab8508e465637a12f642374058574a050cb7a9) 两行网格、按键路由、焦点和图标 | 已推送，待构建和验收 | 用网格复核按键与边界 |
| 2026-12-17 | M3 / V03 素材 | [a595c5d](https://github.com/tonewworld/KGS/commit/a595c5da7cb8f4cd45f63905972436b93ed7c833) 游戏库、行导航、滚动、系统设置入口及空库 | 已推送，待构建和验收 | 补主界面截图和跨行记录，按依赖进入 M4 |

下一条记录沿用上表，注明实际日期、模块、功能提交链接、已验证结果和剩余问题。若下一轮只做验收，在同一模块下追加结果即可。
