# KGS 工作流程与进度交接

更新于 2026-12-17。接手时先看本页，再用远端提交记录核对进度。下一位维护者完成工作后，请更新本页开头的状态、文末的交接记录和 README 进度表。

## 1. 现在接到哪一步

| 项目 | 当前状态 |
|---|---|
| 仓库 | [tonewworld/KGS](https://github.com/tonewworld/KGS)，默认分支 `main`。本机检出路径为 `/Users/KGS`，其他机器使用各自的仓库根目录 |
| 最新功能提交 | [9122a3c · M1 游戏库数据层](https://github.com/tonewworld/KGS/commit/9122a3c8aebf7bd18122f77ba6c3bbeea357e03a)，已推送。其后的文档提交不改变功能版本 |
| 已有基础 | M0 骨架和独立焦点算法已存在。M1 代码已实现，**待项目负责人安排验收**。M2 至 M11 尚未实施 |
| 本轮范围 | 只实现 M1，整理开发和论文计划。按负责人本轮安排，未安装 Android SDK，未构建 APK，未运行单元测试和设备测试。未标记 `m1-done` |
| 论文进度 | 已整理任务书、[十阶段计划和 SUC001 示例](DELIVERY_PLAN.md)。尚未生成 V01 至 V10 正文，也没有送审记录 |
| 下一步 | 优先接收 M1 验收结果。若有失败，先记录复现条件并修复。后续开发从 [M2 最小焦点网格](tasks/M2-focus-wiring.md) 开始。今天未接入主页、手柄或卡片渲染 |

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

**M2 起点**　沿用 [FocusEngine](../app/src/main/java/com/kgs/shell/core/focus/FocusEngine.java)，在 `MainActivity` 接入 `HomeView`、`CardView` 和 `InputRouter`。先验证 2 行 8 列网格上的方向、确认、返回和唯一焦点。保留可复现的按键序列及截图。真实分组、滚动和异步数据展示留给 M3。M3 应在扫描完成后通知界面更新，避免启动时只读取一次空快照。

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
| 2026-12-17 | M1 / V01 素材 | [9122a3c](https://github.com/tonewworld/KGS/commit/9122a3c8aebf7bd18122f77ba6c3bbeea357e03a) 后台扫描、缓存、隐藏、六个用例和验收步骤 | 已推送，构建及测试待负责人安排 | 验收 M1，随后接入 M2 |

下一条记录沿用上表，注明实际日期、模块、功能提交链接、已验证结果和剩余问题。若下一轮只做验收，在同一模块下追加结果即可。
