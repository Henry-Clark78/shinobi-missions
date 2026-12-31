# 忍者任务卷轴

适用于 Minecraft 1.21.1、NeoForge 21.1.268 和 Java 21。将构建好的 JAR 放入 test1 的 mods 文件夹。多人游戏需要服务端安装才能保存进度并结算奖励，客户端安装后可使用卷轴界面。

- 默认按 J 或输入 `/mission` 打开卷轴。可以在控制设置中改键。
- D、C、B、A、S 每级五项。初始名称和目标显示“待定”。接取后击杀敌对生物进行测试，达到要求后手动交付领取经验和积分。
- `/mission list` 浏览任务，`/mission status` 查看进度，`/mission claim` 交付，`/mission abandon` 请求放弃。
- 启动后可编辑 `config/shinobi_missions.json` 调整击杀数量和奖励，或编辑 `config/shinobi_mission_options.json` 修改名称和目标文字。管理员可用 `/mission reload` 重载。已接任务保留接取时的条件。
- 卷轴背景可用 1.21.1 资源包覆盖 `assets/shinobi_missions/textures/gui/mission_scroll.png`，建议使用 300 × 200 PNG。
- 任务进度由 NeoForge 按玩家保存于世界存档。Fabric 版的存档数据没有自动转换。

用 Java 21 运行 `./gradlew build`（Windows 用 `gradlew.bat build`）。模组 JAR 位于 `build/libs`。
