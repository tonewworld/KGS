# 参考文献（外文）

> 使用说明：★ 为必读，其余按需。每条注明"用于论文哪一部分"，避免读了用不上。
> 检索入口：ACM Digital Library、IEEE Xplore、SpringerLink、Google Scholar。
> 关键词：`console UI`、`spatial navigation`、`focus navigation`、`10-foot UI`、
> `Android launcher`、`server-driven UI`、`software modularity metrics`。

---

## A. 主机交互与人因（第 2 章 / 第 4 章）

**[A1] ★** Microsoft. *Designing for Xbox and TV* [EB/OL]. Microsoft Learn.
<https://learn.microsoft.com/en-us/windows/apps/design/devices/designing-for-tv>

定义了 "10-foot experience"：用户在约 10 英尺外用手柄或遥控器操作电视。
**用途**：第 2 章说明主机 UI 与手机 UI 的根本差异（距离、输入、注意力）。

**[A2] ★** W3C. *CSS Spatial Navigation Level 1* [S]. W3C Working Draft, 26 November 2019.
<https://www.w3.org/TR/css-nav-1/>

规范化的空间导航模型，并明确把"游戏设备用 D-pad 触发空间导航"写入用例。
**用途**：第 4 章焦点算法的标准依据——说明你的"方向 + 距离 + 分组"打分不是拍脑袋。

**[A3] ★** Android Developers. *Navigation on TV* [EB/OL].
<https://developer.android.com/training/tv/get-started/navigation>

D-pad 四向、焦点必须始终可见、焦点记忆。
**用途**：第 4 章的工程约束来源；也是"焦点不能丢"这条验收标准的出处。

**[A4] ★** Xie Z., Wu W., Xue C. Evaluation of the Layout of Home Game Console Interface
Elements Based on Aesthetic Calculation[C]//AHFE 2021.
<https://doi.org/10.1007/978-3-030-80829-7_122>

用美学计算量化主机首页布局，中国作者，方法可直接借鉴。
**用途**：第 2 章相关研究；第 5 章"布局美学评分"可作为辅助指标。

**[A5] ★** Comparison of Xbox One and Steam Joystick-based Operating System User Interface
using KLM-GOMS[J]. Journal of Games, Game Art, and Gamification.
<https://journal.binus.ac.id/index.php/jggag/article/download/7480/4229>

用 KLM-GOMS 建模"摇杆几步能启动一个游戏"。
**用途**：第 5 章可用性实验的**方法模板**——照它的任务分解做你的实验。

---

## B. 移动桌面 / Launcher 研究（第 2 章）

**[B1]** Böhmer M., Krüger A. Gaming the Android OS for Improving the Design of Smartphone
Launchers[R/OL]. 2013.
<https://www.semanticscholar.org/paper/c50098e19f99a501acd91a4cdc34c9f3a477ddba>

把"找应用"设计成一个游戏，测量用户对图标位置的记忆。
**用途**：论证"桌面布局影响检索效率"，为你的行/网格布局选择提供依据。

**[B2]** Böhmer M. *Understanding and Supporting Mobile Application Usage*[D]. Saarland
University, 2013.

博士论文，系统梳理了手机应用使用行为与桌面组织。
**用途**：第 2 章综述的主干文献。

**[B3]** Bhat A. H., Kumari S., Singh A. K., Fida H. Sick: A Search Focused Android
Launcher[C]//2025 8th International Conference on Circuit, Power and Computing Technologies
(ICCPCT). 2025: 1269–1276.

2025 年的 launcher 研究，说明该方向仍在演进。
**用途**：第 2 章"研究现状"的时间锚点——证明不是过时题目。

---

## C. 软件架构与可扩展性度量（第 3 章 / 第 5 章）

**[C1] ★** Parnas D. L. On the Criteria To Be Used in Decomposing Systems into Modules[J].
Communications of the ACM, 1972, 15(12): 1053–1058.
<https://doi.org/10.1145/361598.361623>

信息隐藏与模块划分的奠基论文。
**用途**：第 3 章"为什么按焦点/渲染/主题/数据切分"的理论依据。

**[C2] ★** Chidamber S. R., Kemerer C. F. A Metrics Suite for Object Oriented Design[J].
IEEE Transactions on Software Engineering, 1994, 20(6): 476–493.
<https://doi.org/10.1109/32.295895>

CBO / RFC / LCOM 等面向对象度量。
**用途**：第 5 章扩展性度量的指标来源——用 CBO 对比"单体版 vs 框架版"的耦合度。

**[C3]** Gamma E., Helm R., Johnson R., Vlissides J. *Design Patterns: Elements of Reusable
Object-Oriented Software*[M]. Addison-Wesley, 1994.

**用途**：第 3 章说明所用模式（策略、组合、观察者）时引用，不要通篇罗列。

---

## D. 平台研究 / 主机系统（第 2 章）

**[D1]** Montfort N., Bogost I. *Racing the Beam: The Atari Video Computer System*[M].
Cambridge, MA: MIT Press, 2009.

"Platform Studies" 系列开篇，把主机当作可被工程分析的平台。
**用途**：第 1 章绪论的理论框架。

**[D2]** Altice N. *I Am Error: The Nintendo Family Computer / Entertainment System
Platform*[M]. Cambridge, MA: MIT Press, 2015.

任天堂平台的工程与文化分析。
**用途**：第 2 章说明"主机系统设计"是一个有学术传统的研究对象。

**[D3]** Yan T., Chu D., Ganesan D., Kansal A., Liu J. Fast App Launching for Mobile Devices
Using Predictive User Context[C]//MobiSys 2012.
<https://doi.org/10.1145/2307636.2307648>

用用户上下文预测并预启动应用，以能耗换启动时延。
**用途**：如果论文涉及"启动时延"，这是标准引用；也用于说明"预加载有代价"。

---

## E. 中断与恢复（选读，第 5 章实验设计）

**[E1]** Altmann E. M., Trafton J. G. Memory for Goals: An Activation-Based Model[J].
Cognitive Science, 2002, 26(1): 39–83.

提出 *resumption lag*（恢复延迟）这一测量指标。
**用途**：设计"切换应用后回到任务"的实验指标。

**[E2]** Monk C. A., Trafton J. G., Boehm-Davis D. A. The Effect of Interruption Duration and
Demand on Resuming Suspended Goals[J]. Journal of Experimental Psychology: Applied, 2008,
14(4): 299–317.

**用途**：同上，作为实验设计的参照。

---

## F. 工程规范（第 4 章 / 第 5 章）

**[F1]** Android Developers. *App startup time* [EB/OL].
<https://developer.android.com/topic/performance/issues/launch-time>

冷启动 / 温启动 / 热启动的定义与测量。
**用途**：第 5 章性能指标的准确定义。

**[F2]** Android Developers. *Macrobenchmark overview* [EB/OL].
<https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview>

**用途**：第 5 章数据采集工具。

---

## 检索避坑

1. **不存在"任天堂系统设计论文"**。Horizon OS 的一手资料是逆向文档与安全研究，不是设计论文。
   要写任天堂，用 [D2] 这类平台研究，而不是找官方设计文档。
2. **"console UI" 的学术产出很薄**。真正相关的是 HCI 的 *spatial navigation*、*10-foot UI*、
   *focus-based interaction*，检索时换这几个词命中率高得多。
3. **launcher 方向的中文硕博论文很多**，但外文期刊少。外文部分靠 [B1][B3] 撑，
   其余用会议论文（MobileHCI、TVX/IMX、CHI EA）。
4. **不要引用博客当学术文献**。厂商文档（[A1][A3][F1]）可以作为"工程规范"引用，
   但要与学术文献分开列。
