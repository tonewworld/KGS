# E · 扩展任务（做完 M11 再挑）

> 这些不是必做项。按剩余时间挑，**不要为了"功能多"牺牲主线质量**。

| ID | 任务 | 预估 | 风险 | 建议 |
|---|---|---|---|---|
| E1 | 搜索（名称 + 拼音首字母） | 3h | 低 | 优先做，演示好用 |
| E2 | 主机模式（沉浸 + 免打扰 + 方向锁） | 3h | 低 | 优先做，"系统感"来源 |
| E3 | 待机屏（时钟 + 封面氛围） | 4h | 中 | 视觉加分 |
| E4 | APK/XAPK 导入 | 6h | 高 | 时间充裕再做 |

---

## E1 · 搜索

**目标**：按确认键之外的入口（工具行"搜索"卡）进入搜索页，输入即过滤。

- 匹配：名称包含（忽略大小写）+ 拼音首字母
- 拼音：内置一个精简映射表（约 400 行），不要引入第三方词典库
- 结果复用 `HomeView` 的单行渲染，焦点模型不变
- 空结果要有空状态

**验收**：输入 `ys` 能搜到"原神"；输入不存在的词显示"无结果"；返回后焦点回到搜索卡。

---

## E2 · 主机模式

**目标**：进入 App 即"手机变掌机"。

- 沉浸：`WindowInsetsController.hide(systemBars())` + `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`
- 免打扰：`NotificationManager.setInterruptionFilter(INTERRUPTION_FILTER_PRIORITY)`（需 `ACCESS_NOTIFICATION_POLICY`）
- 方向锁定：`setRequestedOrientation(SCREEN_ORIENTATION_LANDSCAPE)`
- 退出：长按返回键 1.5 秒，或详情页"退出主机模式"

**边界（必须写进论文）**：非 DPC 应用无法阻止用户下拉通知栏/回桌面；免打扰权限可能被拒绝，要降级。

**验收**：进入后状态栏消失；退出后恢复；权限拒绝时提示但不崩溃。

---

## E3 · 待机屏

**目标**：闲置 60 秒进入待机屏（大时钟 + 当前选中游戏的封面氛围），任意按键唤醒。

- 纯黑背景（OLED 省电）
- 封面取色做微弱光晕（复用 `Palette` 或 M4 的 accent）
- 动画降到 30fps 或直接静态
- `FLAG_KEEP_SCREEN_ON` 只在待机屏关闭

**验收**：60 秒后自动进入；按键立即唤醒并回到原焦点；功耗无异常（`batterystats` 粗看）。

---

## E4 · APK / XAPK 导入

**目标**：从文件管理器选 APK，导入后出现在库中。

- `ACTION_OPEN_DOCUMENT` 选文件（`application/vnd.android.package-archive`）
- 单 APK：`PackageInstaller` 会话安装
- XAPK/APKS：解压 zip，识别 base + split，逐个写入同一 session
- 安装后刷新库

**风险**：

- 每次安装都需要用户二次确认，无法静默
- OBB 文件处理复杂，建议第一版不支持
- 上架 Google Play 受 `REQUEST_INSTALL_PACKAGES` 限制（论文中注明）

**验收**：导入一个正常 APK 成功；导入损坏文件失败但不崩溃；导入后卡片出现在库中。
