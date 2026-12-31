# 忍术 · 施术动作 1.3.1

适用于 test1，Minecraft Java 1.21.1、NeoForge 21.1.268、Java 21。

## 在新实例里玩

用支持 Modrinth 整合包的启动器导入 `test1-shinobi-clone-1.2.0.mrpack`，取一个新实例名，例如「test1 动作版」。导入时请联网，启动器会从 Modrinth 下载五个指定版本的第三方模组。整合包不含游戏本体、存档、账号信息或录制用的测试程序。请保留原来的 test1，首次体验建议新建世界。

| 按键 | 操作 |
| --- | --- |
| F5 | 切换越肩、第一人称和正面视角 |
| G | 越肩时切换左右肩 |
| F6 | 开关第一人称身体显示 |
| V | 打开忍术轮盘 |
| Z、X | 上一个、下一个忍术 |
| R | 施术 |
| Shift + R | 选中影分身时收回全部分身，选中通灵之术时送回通灵狼 |
| J | 打开任务卷轴 |
| N、U、M | 放大小地图、路标、世界地图 |

新实例同时把创造模式的载入快捷栏改为 K，避免占用 X。原实例可在「选项 → 控制 → 按键绑定」单独修改上述按键。

## 忍者跑

正常向前疾跑即可触发，默认按住 W 和左 Ctrl。普通行走保持原姿势。起跑时略沉髋，上身向前约 43°，抬头看向前方，双臂向后展开。脚在身下踩实，再向后蹬开。离地后脚跟抬起，小腿随膝盖往前收。停步时逐渐回正。跳跃时一腿前收，一腿留在身后，落地后恢复步幅。需要结印的忍术会接管上身，天照不抬手。

动作使用原版人物的方块比例。屈膝时，裤腿、原版护腿和靴子随小腿一起转动。手动关闭忍者跑后会恢复原来的直腿。跑速、跳高、碰撞箱、视线与攻击判定保持原值。低姿疾跑不能穿过原来站立时进不去的矮洞。

完整包已开启 Not Enough Animations 的忍者跑。手动安装时，先退出游戏，在 `config/notenoughanimations.json` 中将 `narutoRunning` 设为 `true`。改为 `false` 可关闭忍者跑。没有安装该动画模组时，施术和双手检查仍然可以使用。

## 结印规则

- 豪火球、爆风乱舞、凤仙火、影分身、通灵和土流壁需要主手和副手同时空着。主手切到空的快捷栏格子，副手物品放进背包即可。身上的盔甲和其他背包格子不影响结印。
- 任一只手有物品时，按 R 会提示要腾出哪只手。开始结印后，每个游戏刻都会重新检查，直到出手。中途拿起物品会取消这次施术，不消耗查克拉，不扣血，不进冷却。不会自动丢弃、移动或消耗手中物品。腾出双手后需重新按 R。
- 天照按瞳术处理，允许持物。不再抬手或结印。第一人称使用 B 版「视野收紧」，保留眼角血迹和轻颤。
- 豪火球、爆风乱舞、凤仙火、影分身、通灵和天照的前摇固定为 1 秒（20 刻），土流壁为 0.5 秒（10 刻）。保留「印」数值，当前不再缩短前摇。土流壁结印后身体前扑，双手触地，土墙升起后恢复站姿。人物碰撞箱、瞄准和原有移动规则保持不变。
- 玩法检查在服务端进行。单人游戏自带服务端。联机时服主也需安装本附加模组和原有忍术、能力依赖。个人前摇条仅本人可见。附近玩家通过独立的同步数据播放身体动作。

## 合印与通灵动作

需要手势的忍术共用两条方块手臂。第一人称保留玩家的皮肤和袖子，双臂从左右下方收拢，在准星下方合成倒 V。第三人称在胸前合印。结印后，土流壁接双手撑地，通灵接单膝跪地。天照仍由瞳术特效接管。

通灵时，惯用手一侧的膝盖触地，另一脚踩实。背部倾斜，双肩转动，惯用手压向地面，另一臂向后上方展开。左撇子使用镜像动作。第一人称镜头随下跪降低并向下看，起身后恢复。镜头变化只影响渲染，不修改玩家的瞄准或碰撞箱。

## 在现有实例上更新

退出游戏，把旧版 `shinobi-motion` 和 `shinobi-clone` 移到实例外备份，再将 `shinobi-motion-1.3.1-neoforge-1.21.1.jar` 与 `shinobi-clone-1.2.0-neoforge-1.21.1.jar` 放进 `mods/`。本次共用结印已经移到施术动作模组中，需要同时更新这两个文件。回退时同时恢复影分身 1.1.0 和施术动作 1.3.0。请勿同时加载新旧版本。

首次安装建议导入完整包，包含前述忍术及以下客户端模组。

- [Shoulder Surfing Reloaded 5.4.0](https://modrinth.com/mod/shoulder-surfing-reloaded/version/3WHToFgZ)
- [First-person Model 2.8.0](https://modrinth.com/mod/first-person-model/version/UnFqHSAN)
- [Not Enough Animations 1.12.8](https://modrinth.com/mod/not-enough-animations/version/wu7rqD9A)

手动安装首次启动前，可以合并整合包 `overrides/config/` 内的相应设置。请保留自己的 `options.txt`。天照的 B 版对应 `config/shinobi_amaterasu-client.toml` 中的 `style = "PRESSURE"`。之前的爆风乱舞特效仍能通过 `/blastfx old` 和 `/blastfx new` 切换。

## 开发

使用 JDK 21，Windows 运行 `gradlew.bat build`，Linux 或 macOS 运行 `./gradlew build`。如解压工具没有保留可执行权限，可以用 `bash gradlew build`。首次构建需要联网下载 Gradle 和 NeoForge 依赖。输出在 `build/libs/`。源码包中的 `libs/` 仅用于编译，勿重复安装。构建时会自动运行 `checkStride`，也可单独运行 `./gradlew checkStride` 验证步幅、膝部接缝、原版装备贴图、合印和左右手落点。

- `SprintPose.java` 以原版步态相位驱动双腿。先确定髋部，再按躯干长度反推颈部、头部和双肩的位置。`RunningOptionMixin.java` 仅读取 Not Enough Animations 的开关结果。
- `Stride.java` 的两组角度分别控制大腿和小腿，相差半个周期的采样驱动左右腿。角度以竖直向下为零，向后为正。
- `KneeMixin.java` 在原版复制姿势时同步膝关节的相对转角。`LegMesh.java` 按原贴图中线拆分标准腿部模型，两个方块在膝盖处共用一条接缝。异形盔甲和自定义腿部模型没有经过验证。
- `HandSeals.java` 定义双手条件与简体中文提示。`HandSealMixin.java` 分别在写入待释放忍术前、每次执行前摇前检查。切换轮盘不会改变正在结印的技能。
- `ShinobiMotion.java` 按玩家分别采样施术动作。`SealAnimation.java` 定义起手、合掌、出手、打断和收势。`PlayerPoseMixin.java` 在基础动作计算完成后、袖子与外套复制模型前混合姿势。`WallPose.java` 用原版模型手臂和腿的长度计算接地点，同时处理潜行高度。
- `SharedSeal.java` 和 `SealArms.java` 负责两条方块手臂的合印。`KneelPose.java` 与 `SummonContact.java` 负责跪姿、肩部旋转与掌心落点。
- 升级原忍术、能力、天照或动作模组后，需重新核对施术顺序、天照前摇时间和玩家模型的动画顺序。

## 动作参考

- [动画第 54 集](https://naruto-official.com/en/anime/naruto1/list/01_278) 和 [第 96 集](https://naruto-official.com/en/anime/naruto1/list/01_320) 用于核对通灵场景及站位。单膝、按地和后扬手臂的具体角度按玩家描述与方块模型调整。

- [Naruto Run 动画侧面跑步片段](https://knowyourmeme.com/memes/naruto-run)用于观察肩髋位置、视线和双臂拖后的角度。模型按 Minecraft 刚性方块手脚重新计算姿势。
- [Not Enough Animations 的跑步实现](https://github.com/tr7zw/NotEnoughAnimations/blob/1215783ade9c7bf62973848807e3cb28b736de0c/src/main/java/dev/tr7zw/notenoughanimations/animations/hands/NarutoRunningAnimation.java)用于核对触发条件和已有动作。已安装的 1.12.8 版仅设定两臂，补充姿势由施术动作模组完成。
