# 忍者任务卷轴

独立的 Minecraft Java 版 1.21.11 Fabric 附加模组。玩家可直接接取 D、C、B、A、S 五级讨伐任务。模组只提供任务系统，不添加怪物、NPC、忍术、地图或商店，也不依赖其他火影模组。

## 安装与首单

1. 使用 Java 21 和 Minecraft 1.21.11 的 Fabric 配置。开发测试组合为 [Fabric Loader 0.18.6](https://fabricmc.net/use/installer/) 和 [Fabric API 0.141.7+1.21.11](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.141.7+1.21.11/fabric-api-0.141.7+1.21.11.jar)。
2. 把 `shinobi-missions-1.1.0.jar` 和对应版本的 [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=1.21.11) 放到当前游戏实例的 `mods/`。联机时服务器也要安装。不要把源码包、背景包或 `-sources.jar` 放进 `mods/`。
3. 进世界后按 **J**，或输入 `/mission`。按键冲突可在「选项 → 控制 → 按键绑定 → 忍者任务」修改。
4. 选择 D 级，再选 D03，点「接取任务」。关闭卷轴，亲自击败 3 只敌对生物。再次按 J，点「交付领奖」领取 30 点原版经验和 5 点任务积分。

单机直接使用。联机时，客户端安装模组才能显示卷轴。只在服务器安装时可通过命令和聊天中的可点击文字操作。只装在客户端无法让未安装的服务器提供任务。

## 规则与默认值

左侧选择等级，右侧只显示该等级的 5 项任务。点击编号查看详情，按 Esc 或点「< 列表」返回。当前任务在列表中标注「执行中」或「可交付」。升级前请移除旧版 JAR，客户端和服务器一起更新。旧存档中已接任务沿用旧条件，归入相应等级的 01 号。

全部 25 项的名称和目标初始均为「待定」，仍可接取。当前按以下通用击杀数测试，每级的五项共用该级数值。

| 等级 | 编号 | 测试击杀 | 经验点 | 任务积分 |
| --- | --- | ---: | ---: | ---: |
| D | D01–D05 | 3 | 30 | 5 |
| C | C01–C05 | 6 | 70 | 12 |
| B | B01–B05 | 12 | 160 | 28 |
| A | A01–A05 | 20 | 300 | 55 |
| S | S01–S05 | 35 | 600 | 110 |

首次进入世界会生成 `config/shinobi_mission_options.json`。保留全部编号，可逐项修改 `name`（最多 8 字）和 `target`（最多 13 字）。这两个字段只改显示文字，实际判定仍用通用击杀。执行 `/mission reload` 后新接任务使用更新内容。

- 每人同时执行一项。所有等级从一开始即可选，任务可重复完成，无冷却和地理限制。
- 任意维度都可完成。服务端按致死伤害归属计数，支持玩家近战、射击及将攻击者正确归属为玩家的模组伤害。目标须实现原版 `Monster` 接口或属于 `SpawnGroup.MONSTER`。不依赖实体名字或某个固定实体 ID。玩家、普通牲畜和已驯服的宠物均不计入。队友击杀、宠物补刀和纯环境致死不计入自己的任务。部分原版中立生物也属于怪物分类。
- 每次有效击杀在快捷栏上方显示进度。达标后停止累计，手动交付只结算一次。未完成时可二次确认放弃，放弃清空本单进度，不扣已获得的积分。
- 经验单位为原版经验点。任务积分目前用于累计和查询，可作为后续兑换系统的入口。积分、交付次数、当前任务及其进度随玩家保存在当前世界，死亡重生、退出再进入时保留。已发放的原版经验遵循游戏自身的死亡规则。
- 卷轴不会暂停世界。战斗中查看任务时注意周围。

## 命令

| 命令 | 用途 |
| --- | --- |
| `/mission` | 打开卷轴。没有客户端界面时显示文字列表 |
| `/mission list` | 选择任务等级 |
| `/mission list B` | 只列出 B01 至 B05 |
| `/mission accept B 3` | 接取 B03，等级不区分大小写，省略序号默认 1 |
| `/mission status` | 查看当前目标、进度、累计积分及交付次数 |
| `/mission claim` | 交付已完成的任务 |
| `/mission abandon` | 显示放弃确认，点击聊天提示确认即可 |
| `/mission abandon confirm D 3` | 确认放弃 D03，等级和编号须与当前任务一致 |
| `/mission reload` | 管理员重载配置，需要原版游戏管理员权限等级 2 或以上 |

## 换成自己的背景

背景是独立 PNG。文字、按钮、进度条和等级标记由界面代码绘制，换图时无需重画它们。

1. 将可选的 `shinobi-missions-background-1.21.11.zip` 解压到当前实例的 `resourcepacks/shinobi-missions-background/`。确保 `pack.mcmeta` 直接位于该目录下。
2. 用自己的 PNG 替换其中的 `assets/shinobi_missions/textures/gui/mission_scroll.png`。文件名、大小写和目录保持一致。推荐 **1200 × 800**，其他 3∶2 图片也可。完整图片会铺满 300 × 200 的界面，其他比例会被拉伸。
3. 在「选项 → 资源包」启用「忍者任务卷轴 · 自定义背景」，优先级放在其他覆盖同一文件的资源包上方。后续覆盖 PNG 后按 **F3 + T** 重新加载。禁用该包即恢复自带底图。

底图建议保留浅色文字区。下表坐标以图片左上角为原点，以 1200 × 800 模板的像素为单位。

| 区域 | 横向范围 | 纵向范围 |
| --- | --- | --- |
| 标题、累计数据、关闭按钮 | 80–1120 | 80–168 |
| 五级任务列表 | 80–420 | 192–696 |
| 任务详情、进度和奖励 | 492–1116 | 196–548 |
| 操作按钮 | 492–1116 | 600–692 |

如果直接改源码，替换 `src/main/resources/assets/shinobi_missions/textures/gui/mission_scroll.png`。布局在 `MissionScreen.java`，配色和进度条在 `ScrollStyle.java`。

## 调整任务平衡

第一次启动世界或服务器时会生成 `config/shinobi_missions.json`。联机使用服务器配置。每个等级有三项数值，例如 D 级的默认配置片段为

```text
"D": { "kills": 3, "experience": 30, "points": 5 }
```

保留 D、C、B、A、S 五个条目。击杀数为 1–9999 的整数，经验和积分各为 0–99999 的整数。不要写注释或添加额外字段。保存后执行 `/mission reload` 或重新启动世界。已接任务保留接取时的目标和奖励，更新只影响之后的新任务。重载失败时保留上一次有效配置。启动时配置损坏则使用默认值并保留原文件供修复。

## 从源码构建

安装完整的 JDK 21。在项目目录执行 `./gradlew build`，Windows 使用 `gradlew.bat build`。首次构建需要联网获取 Gradle、Minecraft 与 Fabric 依赖。

- 安装包生成在 `build/libs/shinobi-missions-1.1.0.jar`。
- 背景资源包模板生成在 `build/distributions/shinobi-missions-background-1.21.11.zip`。
- `./gradlew test` 运行任务逻辑及配置测试。使用 `./gradlew -PclientTests runClientGameTest` 可在图形环境中运行 Fabric 客户端测试。无显示器的 Linux 可使用 `xvfb-run -a ./gradlew -PclientTests runClientGameTest`。每次测试会重建 `build/run/clientGameTest/` 临时目录，请勿在其中放入自己的存档。
- 任务模型位于 `model/`。服务端结算、击杀判定和玩家数据保存在 `server/MissionService.java`。积分可在服务端线程通过 `MissionService.getLog(player).points()` 读取。玩家数据以 Fabric 持久化附件 `shinobi_missions:missions` 写入当前存档。
