# 火遁 · 爆风乱舞特效

适用 test1 的 Minecraft Java 1.21.1、NeoForge 21.1.268、Java 21 和 shinobi-jutsu 0.1.0。技能标识为 `blast_wave`。这个客户端附加包只改变画面。

## 安装和回调

1. 保留原有的 `shinobi-jutsu.jar`、`shinobi-core.jar`、`shinobi-hud.jar` 和它们的依赖。
2. 把 `shinobi-blast-fx-1.0.0-neoforge-1.21.1.jar` 放到客户端的 `test1/mods` 后启动。服务端无需安装。默认启用新版。
3. 和原来一样选中「火遁·爆风乱舞」后按 R。输入下表的本地命令即可切换效果，不需要管理员权限。

| 命令 | 效果 |
| --- | --- |
| `/blastfx old` | 使用原模组的渲染和蓄力粒子 |
| `/blastfx new` | 使用新版三股旋转火浪 |
| `/blastfx` | 切换当前模式 |

选择保存在 `config/shinobi_blast_fx-client.toml`。退出游戏后，也可以把 `enabled` 改成 `false` 使用旧版。彻底卸载时只移走新增的特效 JAR。原版备份 ZIP 只用于找回遗失的原忍术文件，正常切换不用解压。

## 画面和联机

- 第一人称保留中心视野，蓄力火苗环绕准星转动，出手后外焰向前翻卷，收尾时散成方形余烬。
- 火浪沿用原版实体的方向、同步距离和方块遮挡检测。伤害、击退、点燃、冷却、查克拉和结印时间仍由原模组处理。无新增方块、物品或存档数据。
- 额外的命中火星需要客户端同时收到直接忍术伤害和附近的火浪。高延迟时可能只看到原版受击与燃烧。游戏粒子设置为「最少」时隐藏额外火星。
- 联机时各自选择显示模式。其他玩家无需安装这个附加包。默认不依赖能力图、天照、任务模组或光影。

## 开发

在项目根目录用 Java 21 运行 `./gradlew clean build`，Windows 使用 `gradlew.bat clean build`。输出文件在 `build/libs`。首次构建需要下载 Gradle 和 NeoForge 依赖。

`libs/shinobi-jutsu.jar` 是用户提供的原版编译依赖，不打进特效 JAR。`art/FireAtlas.java` 是本版像素火焰图集的生成程序。图集已在资源目录里，调整配色后可用 `java art/FireAtlas.java` 重新生成。渲染入口是 `VortexRenderer.java`。

升级原忍术模组时需重新核对 FlameTrail 的长度、消散和遮挡接口、FlameTrailRenderer 的参数以及蓄力粒子参数。当前依赖固定为 0.1.0。
