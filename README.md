# 神秘工匠:重生 / Thaumic Tinkerer Reborn

![License](https://img.shields.io/badge/License-CC%20BY--NC--SA%203.0-green)

![MC](https://img.shields.io/badge/Minecraft-1.12.2-red)

---

## 项目介绍 / Introduction

神秘工匠:重生（Thaumic Tinkerer Reborn）是将 Vazkii 的经典模组 **神秘工匠（Thaumic Tinkerer）** 移植到 **Minecraft 1.12.2**（Forge 14.23.5.2860，协议 / License: CC BY-NC-SA 3.0）的重生版本。原作基于神秘时代 4（Thaumcraft 4 / 1.7.10），本移植以 **FOREVA**（Thaumcraft 4 的 1.12.2 移植版）为主模组，将神秘工匠的物品、方块、法杖焦点、附魔、研究、基岩维度等内容逐项按原作者源码核对移植。

Thaumic Tinkerer Reborn is a revival port of Vazkii's classic mod **Thaumic Tinkerer** to **Minecraft 1.12.2** (Forge 14.23.5.2860, licensed under CC BY-NC-SA 3.0). The original was built on Thaumcraft 4 (1.7.10); this port targets **FOREVA** (the 1.12.2 Thaumcraft 4 port) as its host mod, and every item, block, wand focus, enchantment, research entry and dimension was ported line-by-line against the original author's source code.

核心内容 / Highlights:

- **灵宝与觉醒装备**：灵液杖柄 / 灵布法杖系、灵宝工具与护甲、觉醒（KAMI）级工具与靴子，全部按原作注魔配方还原（Ichor & awakened gear, ported to the KAMI research tier）
- **法杖焦点**：挖掘、熔炼、治疗、末影箱、念力、偏转、飞行、位能闪现、暗影射线、汲取经验、回响（仙域传送）等十余种（A dozen wand foci, from excavation to recall）
- **实用装置**：磁体与生物磁铁（黑白名单）、要素漏斗、矢量转位仪、位域界面、活化工作台、悬浮平台与中继、仙域平台（Utilities: magnets, element funnel, transvector gadgets, animated tablet, platforms）
- **渗透附魔台**：独立于注魔祭坛的渗透附魔系统，14 条灌注附魔（The Osmotic Enchanter and fourteen infusion enchantments）
- **基岩维度（仙域）**：基岩传送门、仙域之门与召唤核心、回响焦点绑定传送（The Bedrock dimension: portals, warp gates and the Recall focus）
- **灵魂要素系统**：灵魂模具印刻生物、凝缩 / 灌注灵魂要素、灵魂召唤（Mob soul aspects: mould, condensing and infusion recipes）
- **更多玩法**：蕴魔作物四阶段种植、元素气体与超能闪耀之光、血之剑、咒布、知识共享之书、无底袋、各类护身符与指环（Infused crops, elemental gases, blood sword, spell cloth, share tome, endless pouch, talismans and rings）
- 完整的魔导手册研究树（Full thaumonomicon research tree）

---

## 项目图片 / Screenshots

### 物品图鉴 / Item gallery

![创造物品栏：方块与装置 Creative inventory: blocks and gadgets](picture/item1.png)

![创造物品栏：焦点、饰品与装备 Creative inventory: foci, trinkets and gear](picture/item2.png)

![灵魂要素与灵宝材料 Mob aspects and ichor materials](picture/item3.png)

### 游戏实拍 / In-game shots

![雨夜中的觉醒灵宝护甲 Awakened Ichorcloth armor in a rainy night](picture/item4.png)

![觉醒灵宝护甲（白天）Awakened Ichorcloth armor by day](picture/item5.png)

![渗透附魔台 Osmotic Enchanter](picture/item6.png)

---

## 已实现物品 / Implemented Items

以下为模组中的全部物品与方块 / All items and blocks in the mod:

### 材料 / Materials

| 名字 Name                                           | 用途 Purpose                                                  | 获取途径 Obtainment                                      |
| ------------------------------------------------- | ----------------------------------------------------------- | ---------------------------------------------------- |
| 下界碎片 / 末影碎片 Nether Shard / Ender Shard            | 注魔材料（灵宝系与觉醒系装备） Infusion material for ichor & awakened gear | 下界 / 末地怪物掉落 Mob drops in the Nether / the End        |
| 灵液 Ichor                                          | 灵宝系核心材料 Core ichor-tier material                            | 坩埚合成（死灵祭坛产物） Crucible crafting                       |
| 灵布 Ichorcloth                                     | 灵布护甲与杖柄材料 Ichorcloth armor & wand rod material              | 灵液 + 线合成（死灵祭坛） Crafted from Ichor (spider river)     |
| 灵宝 Ichorium                                       | 灵宝工具与杖端材料 Ichorium tools & wand cap material                | 坩埚 / 注魔合成 Crucible / infusion crafting               |
| 灵宝粒 Ichorium Nugget                               | 灵宝合成中间件 Ichorium crafting intermediary                      | 灵宝分解 / 合成 From Ichorium                              |
| 灵宝杖端 Ichorium Wand Cap                            | 法杖杖端（减耗） Wand cap (vis cost reduction)                      | 奥术合成 Arcane crafting                                 |
| 灵布包层银树杖柄 Ichorcloth Strapped Silverwood Wand Core | 法杖（staff）杖芯 Staff core                                      | 注魔合成 Infusion crafting                               |
| 烟黑石英 Dark Quartz                                  | 建筑方块系与合成材料 Building block line & crafting                   | 灵液 + 石英等合成 Crafted from Ichor and quartz             |
| 息壤 Protoclay                                      | 矢量系装置与平台材料 Transvector gadget & platform material           | 坩埚合成 Crucible crafting                               |
| 灵魂要素 Mob Aspect                                   | 生物要素精华（风/火/地/水/序/混沌等） Essence of a mob's aspect             | 击杀生物掉落 Dropped by mobs                               |
| 稠密灵魂要素 Condensed Mob Aspect                       | 浓缩版，注魔用量更大？×8 要素 Condensed form, 8× aspect                  | 9 合 1 奥术合成（可逆向） Arcane crafting (9→1, reversible)    |
| 注魔灵魂要素 Infused Mob Aspect                         | 最高浓缩，×72 要素 Highest condensation, 72× aspect                | 9 合 1 稠密要素 Arcane crafting from condensed            |
| 仙域珍珠 Sky Pearl                                    | 仙域系与回响焦点材料 Sky-tier & recall focus material                 | 死灵祭坛合成 Spawner crafting                              |
| 蕴魔种子 / 蕴魔谷物 Imbued Seeds / Grain                  | 种植蕴魔作物 Grow imbued crops                                    | 蕴魔作物收获 / 注魔种子 Harvested from imbued crops / infusion |

### 法杖核心 / Wand Foci

| 名字 Name                                | 用途 Purpose                                        | 获取途径 Obtainment                |
| -------------------------------------- | ------------------------------------------------- | ------------------------------ |
| 法杖核心：伊夫利特之辉 Wand Focus: Efreet's Flame | 熔炼与点燃方块 Smelts and ignites blocks                 | 注魔合成（火焰焦点基底） Infusion crafting |
| 法杖核心：愈合 Wand Focus: Mending            | 治疗生物 Heals entities                               | 注魔合成 Infusion crafting         |
| 法杖核心：末影裂痕 Wand Focus: Ender Rift       | 远程访问末影箱 Opens the ender chest remotely            | 注魔合成 Infusion crafting         |
| 法杖核心：念力 Wand Focus: Telekinesis        | 隔空操作实体与方块 Manipulates entities / blocks from afar | 注魔合成 Infusion crafting         |
| 法杖核心：扭曲 Wand Focus: Deflect            | 偏转投射物 Deflects projectiles                        | 注魔合成 Infusion crafting         |
| 法杖核心：升腾 Wand Focus: Uprising           | 飞行 Flight                                         | 注魔合成 Infusion crafting         |
| 法杖核心：转移 Wand Focus: Dislocation        | 远程搬运方块 Teleports blocks                           | 注魔合成 Infusion crafting         |
| 法杖核心：阴影之束 Wand Focus: Shadowbeam       | 暗影射线伤害 Shadows beam damage                        | 注魔合成 Infusion crafting         |
| 法杖核心：经验抽取 Wand Focus: Experience Drain | 抽取经验 Drains experience                            | 注魔合成 Infusion crafting         |
| 法杖核心：仙域召唤 Wand Focus: Recall           | 绑定仙域之门并传送 Binds warp gates and teleports          | 注魔合成 Infusion crafting         |

### 工具、护甲与饰品 / Tools, Armor & Trinkets

| 名字 Name                                   | 用途 Purpose                                                          | 获取途径 Obtainment                 |
| ----------------------------------------- | ------------------------------------------------------------------- | ------------------------------- |
| 灵宝镐 / 铲 / 斧 / 剑 Ichorium tools            | 灵宝级工具（可修可附魔） Ichorium-tier tools                                    | 注魔合成 Infusion crafting          |
| 觉醒灵宝镐 / 铲 / 斧 / 剑 Awakened Ichorium tools | 觉醒（KAMI）级终极工具 Awakened (KAMI) tier tools                            | 注魔合成（不稳定度 15） Infusion crafting |
| 灵布头巾 / 法袍 / 护腿 / 靴子 Ichorcloth armor      | 法师护甲，自带 Vis 储存 Mage armor with vis storage                          | 注魔合成 Infusion crafting          |
| 觉醒灵宝四件套 Awakened Ichorcloth armor         | 觉醒级法袍（无尽深渊 / 云霄塔 / 熔岩地幔 / 地平线） Awakened mage armor set              | 注魔合成 Infusion crafting          |
| 揭示之头盔 Revealing Helm                      | 显示魔导透镜扫描点 Reveals scan targets                                      | 注魔合成 Infusion crafting          |
| 咒灵之剑 Cursed Spirit's Blade                | 吸血诅咒之剑 vampiric sword                                               | 注魔合成 Infusion crafting          |
| 防身护身符 Talisman of Cleansing               | 受伤回复生命并清除负面效果 Heals and clears debuffs on damage                    | 注魔合成 Infusion crafting          |
| 汇魔护身符 Talisman of Remedium                | 吸收经验球、储存经验、兑换附魔之瓶 Stores XP, exchanges to bottles                   | 注魔合成 Infusion crafting          |
| 猫神护身符 Amulet of the Cat                   | 吸引猫、防摔伤等 Attracts cats, protects from falls                         | 注魔合成 Infusion crafting          |
| 黑洞指环 Ring of the Black Hole               | 吸取掉落物（便携洞焦点基底） Vacuum item pickup                                   | 注魔合成 Infusion crafting          |
| 无底袋 Ichor Pouch                           | 13×9 大容量随身背包 Large 13×9 inventory                                   | 注魔合成（收纳袋焦点基底） Infusion crafting |
| 知识共享之书 Tome of Knowledge Sharing          | 与绑定玩家共享研究进度 Shares research progress                                | 奥术合成 Arcane crafting            |
| 世界塑造者的观察镜 Placement Mirror                | 放置镜像，平面铺方块 Places blocks in a plane                                 | 奥术合成 Arcane crafting            |
| 矢量变换绑定器 Transvector Connector             | 绑定矢量系装置的连接器 Binds transvector gadget pairs                          | 奥术合成 Arcane crafting            |
| 灵魂模具 Soul Mould                           | 击杀生物印刻物种，配死灵祭坛 / 生物磁铁使用 Imprints a species for the spawner / magnet | 坩埚合成 Crucible crafting          |
| 魅惑之布 Enchanted Cloth                      | 清除物品附魔 Removes enchantments from items                              | 坩埚合成 Crucible crafting          |
| 烟雾驱散器 Gas Remover                         | 清除区块内全部气体 Clears all gas in the chunk                               | 奥术合成 Arcane crafting            |
| 光明 / 暗影气瓶 Gaseous Light / Shadow          | 放置光明 / 暗影气体 Places gas clouds                                       | 坩埚合成 Crucible crafting          |
| 超能闪耀之光 Bright Nitor                       | 常驻强光光源，穿戴后续期 Permanent light source                                 | 坩埚合成 Crucible crafting          |
| 元素药水 Potion of Aer/Ignis/Terra/Aqua       | 四元素增益药水 Elemental buff potions                                      | 坩埚合成 Crucible crafting          |

### 方块 / Blocks

| 名字 Name                                   | 用途 Purpose                                                        | 获取途径 Obtainment                        |
| ----------------------------------------- | ----------------------------------------------------------------- | -------------------------------------- |
| 烟黑石英块 / 雕琢 / 柱状 / 台阶 / 楼梯 Dark Quartz set | 建筑方块 Building blocks                                              | 奥术合成 Arcane crafting                   |
| 渗透附魔台 Osmotic Enchanter                   | 渗透附魔系统核心（14 条专属附魔） Core of the osmotic enchanting system          | 奥术合成 Arcane crafting                   |
| 奥法修复台 Arcane Repairer                     | 自动修复工具 / 护甲 Auto-repairs tools / armor                            | 奥术合成 Arcane crafting                   |
| 活化工具台 Animation Tablet                    | 随身携带的工作台，六面可交互 Portable crafting table, interactable on all sides | 奥术合成 Arcane crafting                   |
| 死灵祭坛 Spawner of Souls                     | 用灵魂模具定制刷怪笼 Custom spawner via soul mould                          | 奥术合成 Arcane crafting                   |
| 奥术念力磁铁 / 生物磁铁 Arcane Magnet / Mob Magnet  | 吸取物品 / 生物（黑白名单可调） Pulls items / mobs (whitelist / blacklist)      | 奥术合成 Arcane crafting                   |
| 要素漏斗 Element Funnel                       | 方块与容器间转移要素 Transfers aspects between blocks and containers        | 奥术合成 Arcane crafting                   |
| 矢量转位仪 Transvector Dislocator              | 红石触发交换两个绑定位置 Swaps two bound positions on redstone                | 奥术合成 Arcane crafting                   |
| 矢量变换接口 Transvector Interface              | 远程访问绑定容器 / 方块 Remote access to bound containers                   | 奥术合成 Arcane crafting                   |
| 守护薄膜 / 力场 Guard / Forcefield              | 防护屏障 Protective barriers                                          | 奥术合成 Arcane crafting                   |
| 元素之焰（风/火/地/水/序/混沌） Elemental Fire         | 六种元素火焰，效果各异 Six elemental fires with distinct effects             | 注魔合成 Infusion crafting                 |
| 光明气体 / 暗影气体 Gaseous Light / Shadow        | 照明 / 遮挡视线的气体云 Light / vision-blocking gas clouds                  | 气瓶放置 Placed from bottles               |
| 基岩传送门 Bedrock Portal                      | 通往基岩维度（仙域） Leads to the Bedrock dimension                         | 死灵祭坛框架构建 Built via the spawner frame   |
| 仙域之门 Warp Gate                            | 维度内定点传送门 Fixed warp gate in the dimension                         | 仙域珍珠构建 Built with Sky Pearls           |
| 仙域平台 Mobilizer                            | 沿悬浮平台中继轨道载具穿行 Rideable platform vehicle                           | 奥术合成 Arcane crafting                   |
| 悬浮平台 Platform                             | 玩家潜行可穿行的移动平台 Movable platform players can sneak through           | 注魔合成 Infusion crafting                 |
| 悬浮平台中继 Mobilizer Relay                    | 仙域平台轨道中继 Relay node for the mobilizer                             | 奥术合成 Arcane crafting                   |
| 蕴魔耕地 / 蕴魔作物 Imbued Soil / Crops           | 种植四元素蕴魔作物 Grow the four elemental crops                           | 坩埚合成 / 种植 Crucible crafting / planting |

### 附魔 / Enchantments

十四条专属附魔通过**渗透附魔台**施加（The fourteen enchantments are applied via the Osmotic Enchanter）：

| 名字 Name              | 作用对象 Applies to        | 效果 Effect                                         |
| -------------------- | ---------------------- | ------------------------------------------------- |
| 腾迅 Ascent Boost      | 靴子 Boots               | 跳跃提升 Higher jumps                                 |
| 燃烧之触 Autosmelt       | 镐 / 铲 Pickaxe / Shovel | 挖掘产物自动熔炼 Auto-smelts mining drops                 |
| 解离 Desintegrate      | 工具 Tools               | 挖掘产物直接分解为要素 Drops convert to aspects              |
| 群战 Dispersed Strikes | 武器 Weapons             | 攻击溅射周围敌人 Splash damage around the target          |
| 致命一击 Final Strike    | 武器 Weapons             | 对残血目标增伤 Bonus damage on low-health targets        |
| 单杀 Focused Strikes   | 武器 Weapons             | 单体伤害加深 Bonus damage to a single target            |
| 猫爪 Pounce            | 靴子 Boots               | 冲刺扑击 Leap forward while sprinting                 |
| 即时战备 Quick Draw      | 弓 / 武器 Bow / weapons   | 快速拉弓 / 切换 Faster draw / equip                     |
| 碎裂 Shatter           | 镐 Pickaxe              | 破坏石质方块更快，对护甲穿透 Breaks stone faster, pierces armor |
| 震荡波 Shockwave        | 武器 Weapons             | 攻击释放震荡波 Shockwave on hit                          |
| 落雪 Slow Fall         | 靴子 Boots               | 缓降 Slow falling                                   |
| 英勇 Valiance          | 护甲 Armor               | 低生命时提升防御 Greater defense at low health            |
| 吸血 Vampirism         | 武器 Weapons             | 攻击回复生命 Heals on hit                               |
| 隧道 Tunnel            | 镐 Pickaxe              | 直线连锁挖掘 1×N tunnel excavation                      |

---

## 测试用的 Forge 版本 / Tested Forge Version

| 项 / Item                 | 版本 / Version                                 |
| ------------------------ | -------------------------------------------- |
| Minecraft                | 1.12.2                                       |
| Forge                    | 14.23.5.2860                                 |
| 主模组 / Host mod           | FOREVA（Thaumcraft-1.0.0-universal.jar）       |
| 前置 / Dependency          | Baubles（实测 / tested: BaublesEX-1.12.2-2.3.7） |
| Mixin 加载器 / Mixin loader | MixinBooter 12.5                             |
| Java                     | **8**（必须 / required）                         |



---

## 安装方法 / Installation

1. 安装 Minecraft 1.12.2 与对应版本的 Forge（Install Minecraft 1.12.2 and matching Forge）
2. 将 FOREVA（Thaumcraft）、Baubles 与 MixinBooter 的 jar 放入 `mods` 文件夹（Put the FOREVA, Baubles and MixinBooter jars into your `mods` folder）
3. 将本模组的 `ThaumicTinkererReborn-1.0.0.jar` 放入同一 `mods` 文件夹（Drop `ThaumicTinkererReborn-1.0.0.jar` into the same `mods` folder）
4. 启动游戏，在魔导手册中解锁「神秘工匠」研究分页（Launch the game and unlock the Thaumic Tinkerer research tab in your thaumonomicon）

---

## 自行构建 / Building from Source

```bash
# 1. 准备依赖（放入 libs/）Place dependencies into libs/:
#    - Thaumcraft-1.0.0-universal.jar   (FOREVA，随构建环境自备 / obtain it yourself)
#    baubles-stub.jar 已随仓库附带（编译期占位，运行时使用真实 Baubles）
#    baubles-stub.jar ships with the repo (compile-time stub; use real Baubles at runtime)
#    mixinbooter-12.5.jar 已随仓库附带（编译期依赖）
#    mixinbooter-12.5.jar ships with the repo (compile-time dependency)

# 2. 构建 Build（JDK 8）:
bash build.sh
# 产物 / Output: build/libs/ThaumicTinkererReborn-1.0.0.jar
```

- 需要 JDK 8；构建脚本自动定位本机 JDK 与 Gradle 4.10.3（The build script locates the local JDK and Gradle 4.10.3 automatically）
- 本项目因 ForgeGradle 3 离线环境限制，使用 `--offline` 与本地 Gradle 缓存构建（Builds run `--offline` against a local Gradle cache）

---

## 代码语言比例及代码类型 / Language Breakdown

| 语言 / Language | 占比 Share | 类型 Type | 规模 Size |
|---|---|---|---|
| Java | ~78% | 模组逻辑：物品 / 方块 / 焦点 / 附魔 / 研究注册，TileEntity，维度与传送，事件处理器，Mixin Mod logic: registration, tile entities, foci, enchantments, dimension, event handlers, mixins | 141 文件，约 22300 行 141 files, ~22,300 lines |
| JSON | ~14% | 资源描述：物品 / 方块模型、blockstate、配方、mcmod.info Resource descriptors: models, blockstates, recipes, mcmod.info | 190 文件，约 3900 行 190 files, ~3,900 lines |
| .lang | 本地化 | 简体中文 / English（US） Localization: zh_CN / en_US | 2 文件，各约 530 行 2 files, ~530 lines each |
| PNG | 贴图 | 物品、方块、要素、研究图标 Textures: items, blocks, aspects, icons | 213 文件 213 files |

代码风格 / Code style: Java 8，面向 1.12.2 MCP stable_39 映射，服务端逻辑与客户端渲染通过 `@SideOnly` 严格分离（Java 8, targeting 1.12.2 MCP stable_39 mappings, with clean server / client separation via `@SideOnly`）。

---

## 协议相关 / Licensing

- 本项目遵循原作 **Thaumic Tinkerer** 的授权 **CC BY-NC-SA 3.0**（署名-非商业性使用-相同方式共享），详见 `LICENSE.txt`（This project is licensed under the **CC BY-NC-SA 3.0**, same as the original Thaumic Tinkerer by Vazkii — see `LICENSE.txt` for full attribution）
- 运行时依赖 FOREVA（Thaumcraft 4 的 1.12.2 移植）与 Baubles，各自授权适用于对应模组；本模组不重新分发 Thaumcraft 4 本体（Runtime dependencies FOREVA and Baubles retain their own licenses; Thaumcraft 4 itself is not redistributed）
- 原作仓库 / Original repo: [Thaumic-Tinkerer/ThaumicTinkerer](https://github.com/Thaumic-Tinkerer/ThaumicTinkerer)（1.7.10 分支）

---

## 模组归属与开发者 / Ownership & Developers

- **gaeakat** — 模组 **Thaumic Tinkerer** 的拥有者（Owner of the **Thaumic Tinkerer** mod）：[MC百科作者页](https://www.mcmod.cn/author/21655.html)
- **Vazkii** — 模组的现任开发者（Current developer of the mod）：[MC百科作者页](https://www.mcmod.cn/author/21579.html)
- **pixlepix** — 模组的前任开发者（Former developer of the mod）：[MC百科作者页](https://www.mcmod.cn/author/21447.html)
- **Eternal__love** — 本模组（Thaumic Tinkerer Reborn）的开发者（Developer of this mod, Thaumic Tinkerer Reborn）：[MC百科用户中心](https://center.mcmod.cn/836358/)

本模组允许被任何人搬运至其他平台，如 MC百科、CurseForge、Modrinth 等（This mod may be reposted by anyone to other platforms such as MC百科 / mcmod.cn, CurseForge, Modrinth, etc.）

现已给予授权搬运至 MC百科的账号 ID 为 **836358**，开发者资质邮箱认证 **2330940045@qq.com**（Reposting authorization on MC百科 / mcmod.cn has been granted to account ID **836358**, with developer identity verified via email **2330940045@qq.com**）

---

*神秘工匠:重生 / Thaumic Tinkerer Reborn — 神秘的工坊从未打烊。/ The arcane workshop never closes.*
