# Agent Note: 设置窗口的双栏导航

Status: implemented

## Problem

设置窗口只有一套全屏返回栈：任意页面都占满整个窗口，宽屏设备上单列列表与设置行把可用宽度浪费在左右留白上。窗口宽度达到平板区间后，从首页进入某个设置页再返回首页，需要反复在两个整屏之间往返。

宽屏分栏需要同时满足三件事。左栏要一直停在首页，不能随着右栏的跳转被推走。右栏要有一个不来自左栏的初始内容，因为首页本身已经占满左栏。返回动作要作用在「当前可见的那一栏」上，而同一路由在两栏里的可回退性并不相同：关于页在单栏栈里能回退，在右栏里是根。

## Decision

**导航器持有三条栈。** `ui/main/compose/nav/Navigator.kt` 是返回栈与返回动作的唯一入口：

| 栈 | 渲染位置 | 根 |
|---|---|---|
| `backStack` | 单栏布局的整屏 | `AppRoute.Index` |
| `homeStack` | 双栏布局的左栏 | `AppRoute.Index`，不参与入栈出栈 |
| `detailStack` | 双栏布局的右栏 | `AppRoute.About` |

`openBranch` 与 `pushDetail` 同时写入 `backStack` 与 `detailStack`，`pop` 同时弹出两者的栈顶，因此布局切换时已打开页面的相对顺序不变。`openBranch` 用于从首页、设置搜索或外部入口选择设置页：两条栈清除根之上的条目后放入目标，单栏栈只保留 `[首页, 目标]`，双栏右栏只保留 `[关于, 目标]`，连续切换二级设置页不会累积旧页。`pushDetail` 用于页面内下钻：两条栈都把目标追加到栈顶，详情页返回父页面；连续切换二级页后统一返回单栏首页或双栏关于页。目标为根路由时只折叠到根。

**设置页层级归属。** 首页直接入口为二级设置页：虚拟键盘、剪贴板与数据均在首页；主题经虚拟键盘页的「外观」分组进入、剪贴板广播经剪贴板页入口进入、WebDAV 云同步经数据页进入，三者都走 `pushDetail`，返回各自父页。数据页由高级设置的数据分组拆出，首页入口位于 Fcitx 分组末尾，图标沿用原数据组 WebDAV 行的 `Backup`；数据页内 WebDAV 行使用原二级页的 `UploadCloud`，与本地导出的图标暂时重复。

**持久化只保存单栏栈。** `Navigator.Saver` 把 `backStack` 编为 JSON；`homeStack` 恒定，`detailStack` 由 `backStack` 按构造规则重建。多份状态分开持久化会在恢复后互相不一致。

**布局切换由窗口宽度决定。** `FcitxComposeApp.kt` 的 `MainNavHost` 用 `BoxWithConstraints` 读 `maxWidth`，小于 600 dp 渲染单栏，否则渲染左栏 `weight(1f)`、右栏 `weight(2f)` 的 `Row`，两栏之间是 `VerticalDivider`。分栏的转场圆角传 `0.dp`，因为两栏都不贴屏幕边缘。

**返回按钮的可用性随所在列变化。** `AppNavDisplay` 经 `LocalNavCanPop` 提供「当前渲染的栈是否还有可回退页面」，`navBackIfCanPop()` 据此返回 `Navigator.pop` 或 `null`。页面 composable 的 `onBack` 因此统一为 `(() -> Unit)?`，为 `null` 时不渲染返回按钮。

## Alternatives considered

**两栏各建一个 `Navigator`。** 每栏自带保存与恢复，语义直观。代价是两栏的栈会各自漂移，从单栏切到双栏时右栏无法得知用户已经在单栏里打开了哪些页面；恢复后两份持久化状态也需要额外的对账规则。

**右栏根路由仍用首页，靠内容区分。** 只保留一条栈，左栏渲染 `backStack.first()`、右栏渲染 `backStack`。代价是首页在双栏下会被渲染两次，两个 `NavDisplay` 抢同一份 `contentKey`，miuix-nav 在 reconcile 时直接抛异常。

**右栏初始内容留空，由用户先选。** 打开应用先看到半屏空白，需要额外的空态页面与文案。

**保留 `onBack: () -> Unit`，根路由上传空实现。** 顶栏会出现点了没反应的返回按钮。

## Consequences

单栏布局下整屏、整栈，根路由上按返回键把任务退到后台。从首页选中的二级设置页返回首页，其内部详情页逐层返回该二级页。

双栏布局下左栏恒定首页，右栏从关于页开始。任一栏的根路由都不显示返回按钮；右栏打开二级设置页或详情页后显示，返回退右栏栈顶。左栏连续切换二级设置页替换当前分支，右栏返回落点为关于页；右栏内下钻保留详情链。

页面 composable 的 `onBack` 统一为可空类型，新增页面必须处理 `null`（`PageScaffold` 已经如此），否则根路由上会出现无效的返回按钮。

`AppRoute.About` 同时是「单栏里可回退的普通页」与「右栏的根」，任何依赖「根路由必为 `AppRoute.Index`」的假设都不再成立。

## 必需验证

`./gradlew.bat :app:compileDebugKotlin` 通过；`./gradlew.bat :app:testDebugUnitTest` 通过（`VibratorCompatTest` 的 Robolectric 桩缺失为既有失败）。设备验证：手机竖屏单栏往返、平板双栏下左栏点选右栏已打开的页面回到该页、右栏根路由无返回按钮、双栏转单栏后返回链完整、进程重建后右栏恢复到原页面。
