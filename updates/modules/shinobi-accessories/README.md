# 忍者饰品 1.0.0

适用 Minecraft Java 1.21.1、NeoForge 21.1.268、Java 21。联机时在客户端和服务端同时安装。独立运行，无需 Curios 或其他忍者模组。

## 在游戏中使用

1. 从创造模式的「战斗用品」中取出写轮眼，或在有权限时执行 `/give @s shinobi_accessories:sharingan`。
2. 按 E 打开物品栏，点带眼睛图案的「饰品」。如果鼠标正拿着物品，先把它放回格子。
3. 把写轮眼放进「眼睛」栏。也可以在饰品页按住 Shift 单击写轮眼来快速装卸。右上角箭头返回物品栏。

每位玩家有一个独立的眼睛栏，初始为空。一次只能放一件，不占头盔栏。背包满时快速卸下会保留原装备。装备随角色存档。默认死亡掉落，开启 `keepInventory` 时保留。遵守绑定和消失诅咒的限制。

这版只实现饰品装备与存储。写轮眼暂时是测试物品，没有合成配方、属性加成或瞳术效果。家族和天照的释放条件保持原样。

## 扩展眼睛饰品

要允许其他物品放进眼睛栏，可在数据包中添加 `data/shinobi_accessories/tags/item/eyes.json`。将下面的示例 ID 换成已注册的物品 ID。

```json
{
  "replace": false,
  "values": ["your_mod:eye_item"]
}
```

其他模组可以用 `dev.shinobi.accessories.Accessories.equipped(player)` 读取装备的副本，用 `Accessories.accepts(stack)` 查询物品能否放入。服务端管理装备，仅向本人同步。变更标签后，已装备的旧物品仍可取回。

## 构建

使用 JDK 21 运行 `./gradlew build`（Windows 用 `gradlew.bat build`），输出在 `build/libs/`。16×16 像素材质已包含在资源中。如需重新绘制，可编辑并运行 `node tools/item.mjs`。
