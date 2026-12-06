# M1 · 数据层：扫描、缓存、隐藏

| 项 | 值 |
|---|---|
| 依赖 | M0（骨架，已完成） |
| 预估 | 4 agent 小时 |
| 交付物 | `data/DefaultGameRepository.java`、`KgsApp.java` 修改 |
| 验收人 | 仓库所有者 |

---

## 目标

把已有的 `AppScanner` 包装成一个可用的仓储：后台扫描、内存缓存、隐藏过滤、排序稳定。
主页此时还不需要 UI，只要能在日志里看到"扫到了多少应用、多少游戏"。

---

## 交付物

```
app/src/main/java/com/kgs/shell/data/DefaultGameRepository.java
app/src/main/java/com/kgs/shell/KgsApp.java          （修改：持有单例）
app/src/test/java/com/kgs/shell/data/HiddenFilterTest.java   （可选，纯逻辑部分）
```

---

## 接口

```java
public final class DefaultGameRepository implements GameRepository {

    public static DefaultGameRepository get(Context context);   // 进程内单例

    @Override public List<GameItem> getCached();                // 不为 null
    @Override public List<GameItem> refresh();                  // 阻塞，禁止主线程调用
    @Override public void setHidden(String packageName, boolean hidden);
    @Override public List<String> hiddenPackages();
}
```

内部：

- `ExecutorService`（单线程即可）用于 `refresh()`
- `SharedPreferences`（`kgs_prefs`，key `hidden_packages`，类型 `StringSet`）
- `volatile List<GameItem> cache`，初始为 `Collections.emptyList()`

---

## 实施步骤

1. 实现 `DefaultGameRepository`，构造函数注入 `Context` 与 `AppScanner`。
2. `refresh()`：
   - `AppScanner.scanInstalled()`
   - 过滤掉 `hiddenPackages()` 中的包名
   - 写入 `cache`，返回新列表
3. `setHidden()`：更新 `StringSet` → 如果该包在缓存里则移除/加回 → 不触发重扫。
4. `KgsApp.onCreate()`：`DefaultGameRepository.get(this)` 预热，并在后台线程执行一次 `refresh()`。
5. 加日志：`Log.i("KGS", "scan: launchable=" + all + ", games=" + games)`。
6. `getCached()` 返回 `Collections.unmodifiableList`，防止调用方修改。

---

## 验收

### 1. 构建与安装

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -n com.kgs.shell/.ui.MainActivity
adb logcat -s KGS
```

**预期**：出现一行 `scan: launchable=NN, games=MM`，且 `NN` 与下面数量接近（差 1~2 属正常，因为排除了自己）：

```bash
adb shell pm list packages -3 | findstr /c:"package:" | find /c "package:"
```

### 2. 隐藏生效

- 临时在 `KgsApp` 里调用 `setHidden("<某个包名>", true)`，重启应用
- **预期**：下次 `refresh()` 后该包不在 `cache` 中（加一行日志验证）
- 验证后移除临时代码

### 3. 线程约束

- 在 `MainActivity.onCreate` 里**不要**调用 `refresh()`（会 ANR）
- 用 `adb shell dumpsys activity` 或 StrictMode 检查无主线程磁盘/包管理调用

---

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
