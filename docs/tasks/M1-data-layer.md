# M1 · 数据层：扫描、缓存、隐藏

| 项 | 值 |
|---|---|
| 依赖 | M0（骨架，已完成） |
| 预估 | 4 agent 小时 |
| 交付物 | `data/DefaultGameRepository.java`、`KgsApp.java` 修改 |
| 验收人 | 仓库所有者 |

---

## 目标

启动时由 `KgsApp` 调用 `refreshAsync()` 预热进程内唯一的游戏库。M1 不改动首页，界面仍为占位页。扫描、偏好读取和写入共用一个后台线程，主线程可以直接读取不可变快照。

**当前已实现，待验收。** 尚未运行构建、单元测试或设备验证。下文记录操作方法和预期行为，实测后再更新结果。

---

## 交付物

```
app/src/main/java/com/kgs/shell/data/DefaultGameRepository.java
app/src/main/java/com/kgs/shell/KgsApp.java          （修改：持有单例）
app/src/main/java/com/kgs/shell/data/GameLibraryCache.java
app/src/test/java/com/kgs/shell/data/HiddenFilterTest.java
```

---

## 接口

```java
public final class DefaultGameRepository implements GameRepository {

    public static DefaultGameRepository get(Context context);   // 进程内单例

    public Future<List<GameItem>> refreshAsync();              // 非阻塞地提交扫描
    @Override public List<GameItem> getCached();                // 不为 null
    @Override public List<GameItem> refresh();                  // 阻塞，禁止主线程调用
    @Override public void setHidden(String packageName, boolean hidden);
    @Override public List<String> hiddenPackages();
}
```

## 数据与并发

- `KgsApp.getGameRepository()` 和 `DefaultGameRepository.get(context)` 返回同一实例。启动后首次扫描完成前，`getCached()` 返回空列表。
- `AppScanner` 按包去重，排除 KGS 自身。游戏排在前面，组内按中文名称排序，重名时按包名排序。游戏标记依次参考系统类别、包名前缀和名称，可能出现误判。
- `GameLibraryCache` 分别保留最近一次完整扫描结果和过滤后的可见列表。显示和隐藏按包名处理，不重新访问包管理器。扫描结束时重新应用最新的隐藏集合，避免较早开始的扫描覆盖用户的新选择。
- 隐藏名单存于 `kgs_prefs` 的 `hidden_packages` 字符串集合。首次读取完成前的显式选择优先于磁盘旧值。写入是异步的，若进程在写入前被终止，最后一次操作可能尚未落盘。
- `refresh()` 在主线程调用时抛出 `IllegalStateException`。后台调用和启动预热共用同一个扫描队列。主线程也不要等待 `refreshAsync()` 返回的 Future。

## 验收

### 1. 构建和缓存用例

在仓库根目录操作，准备 JDK 17、Android SDK 34 和 Gradle 8.7。首次检出若缺少 `gradlew`，先运行 `gradle wrapper --gradle-version 8.7`。

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

预期两个任务均通过。查看 `app/build/reports/tests/testDebugUnitTest/index.html`，核对 `HiddenFilterTest` 的六个用例。它们覆盖空库、原位恢复、扫描期间的修改、隐藏名单重载、启动期间的冲突和快照只读性。偏好重载用集合模拟，仍需用设备验证磁盘持久化。

### 2. 核对启动扫描

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -S -W -n com.kgs.shell/.ui.MainActivity
adb logcat -d --pid="$(adb shell pidof -s com.kgs.shell | tr -d '\r')" -s KGS:I
adb shell cmd package query-activities --brief --components --user current \
  -a android.intent.action.MAIN -c android.intent.category.LAUNCHER \
  | tr -d '\r' | awk -F/ 'NF == 2 && $1 != "com.kgs.shell" {print $1}' | sort -u | wc -l
```

预期出现 `scan: launchable=NN, games=MM, visible=VV`。扫描异步执行，如首帧后还未出日志，稍后重复第三条命令。NN 是过滤前的可启动包数，MM 是其中被识别为游戏的包数，VV 是过滤后的可见包数。未隐藏任何应用时 VV 应等于 NN。最后一条命令按启动入口和包名去重做交叉核对。系统 shell 与应用的可见范围可能不同，不能直接用第三方安装包总数代替可启动包数。

### 3. 隐藏、恢复和重启

使用调试设备，等扫描完成后在 Android Studio 调试器中选择 `MainActivity` 的实例方法栈帧。用 Evaluate Expression 取得 `com.kgs.shell.data.DefaultGameRepository.get(this)`，下文用 `repo` 指代该返回值。

1. 记录 `repo.getCached()` 中一个可见包的包名和排序位置。调用 `repo.setHidden("实际包名", true)`。预期该项立即从新快照消失，`repo.hiddenPackages()` 包含该包名，日志没有新的扫描。
2. 恢复运行，等后台写入完成，再执行 `adb shell am start -S -W -n com.kgs.shell/.ui.MainActivity`。在安装列表不变时，NN 不变，VV 比隐藏前少 1。重新连接调试器，确认该包仍被隐藏。
3. 调用 `repo.setHidden("实际包名", false)`。预期该项回到原位置，且不触发重扫。再次启动确认恢复已持久化。
4. 在调试器检查 `AppScanner.scanInstalled()` 和偏好读写的调用线程，预期均为 `kgs-library`。

## 边界与异常

| 情况 | 期望行为 |
|---|---|
| 没有任何可启动应用 | `cache` 为空列表，不崩溃 |
| `PackageManager` 抛异常 | 捕获，保留旧缓存，日志 `scan failed` |
| 隐藏集合里有已卸载的包 | 忽略，不报错 |
| 连续调用两次 `refresh()` | 第二次覆盖第一次，无并发写（单线程 executor） |

---

## 常见坑

- **不要在 `getCached()` 里做扫描**——那是主线程。
- **不要用 `QUERY_ALL_PACKAGES`**。当前 `<queries>` 声明足够。
- `firstInstallTime` 的逐包查询在应用多时较慢（~200 个约 100ms）。如果 `refresh` 超过 1s，改为惰性查询。

---

## 提交

```
feat(M1): implement DefaultGameRepository with scan cache and hidden filter
```
