# ForgeCraft

基于 [NeoForge](https://neoforged.net/) 的 Minecraft 1.21.1 模组：在中世纪晚期的工坊里，用火候、锤击与淬火把武器锻造成有记忆、会成长、也可能碎裂重生的伙伴。

- Mod ID：`forgecraft`
- 主类：`com.forgecraft.ForgeCraft`
- 版本：`0.2.0`
- 设计基线：[DESIGN.md](DESIGN.md)；任务与实现状态：[TASKS.md](TASKS.md)

## 已实现内容（v0.1.0）

### 工坊四件套（v0.2）

加热、鼓风、锤击、淬火各司其职：

- **锻造炉（Forge Hearth）**：唯一的加热源。右键放入煤/木炭/烈焰棒/煤炭块/岩浆桶；燃料决定最高火候（80–100）与燃烧时长，炉火熄灭后砧开始降温。
- **风箱（Bellows）**：对着砧右键鼓风，一次 +12 火候（不超过燃料上限），10 tick 回气；多人时可以一人鼓风、一人锤击。
- **锻造砧（Forge Anvil）**：只负责锤击、选印、修复与重铸。5 个等级（粗铁 +3 / 精钢 +5 / 矮人 +7 / 陨铁 +9 / 龙焰 +10），有效上限 = min(砧, 材质)；4 槽（武器/剑胚、催化剂、辅助材料、记忆媒介）。
- **淬火桶（Quench Barrel）**：唯一的结算点。右键装入淬火油/血淬瓶/龙焰精华（空桶 = 清水），空手右键把邻近砧上的武器淬火；进度 <100% 只锁定，≥100% 结算。

热循环：炉火每 2 tick 给砧 +1 火候直到燃料上限；锤击消耗热量（完美 -6 / 良好 -8 / 失误 -14）；热量过低锤击无效，需要回炉或鼓风；热量过高会烧裂工件，淬火后归零。热量/进度/品质/裂痕/手感全部服务端结算，客户端只负责显示与提交读数。

### 风险与失败

- 失败阶梯：裂痕（-10% 最大耐久/层）→ 降级 → 碎裂。
- 战斗耐久归零与锻造失败共用一套碎裂规则：+4 以上留下剑胚，低于 +4 只掉碎铁。
- 剑胚保存完整快照（等级、锻印、名字、履历、附魔、伤痕、合缝次数）。
- 补钢 / 合缝（终身 2 次）/ 正火（清除全部裂痕，不重置合缝次数）。
- 悔恨的发条：在锻造砧上对剑胚使用，完整回溯原武器并补满耐久。

### 附魔关系

- 附魔武器不能继续锻打，需先褪魔（锻造砧动作，消耗高纯余烬尘 + 燃料，返还部分经验）。
- 锻造武器永远无法获得 Mending（附魔台与铁砧附魔书都会被拦截）。
- 补钢/合缝/正火不会移除附魔。

### 时光旅人

- 黄昏出现在玩家附近，黎明离开；被攻击立即消失。
- 每次访问只卖 1 根悔恨的发条，价格固定：
  1 个下界合金块 + 32 钻石 + 16 个绿宝石块。
- 右键直接购买（当前版本无商人 GUI），售罄后本次访问不再出售。

### 内容

- 方块：5 种锻造砧、锻造炉、风箱、淬火桶。
- 材料：钢锭、深岩钢锭、余烬尘、高纯余烬尘、淬火油、血淬瓶、龙焰精华、星火结晶、碎铁。
- 签名武器：余烬之刃、守墓人、审判者、银针（均为侧向升级，带固有印）。
- 锻造锤、剑胚、悔恨的发条。
- 中英文语言文件、物品/方块模型与自绘纹理。

## 玩法速览

1. 合成 `锻造炉`（8 石砖 + 熔炉）、`风箱`（木板 + 皮革 + 铁锭）、`淬火桶`（木板 + 铁锭）和 `粗铁砧`（8 铁锭 + 铁块）。
2. 把砧放在炉子旁（4 格内），风箱和淬火桶放在砧旁（3 格内，风箱最好对着砧）。
3. 右键炉子放入燃料点燃；把满耐久的武器（剑/斧/锤）放进砧。
4. 等炉火把武器加热到 40 以上；打开砧，在指针进入金色区域时点“锤击”。热量不够就右键风箱补火，或等炉子回温。
5. 进度 ≥100% 后关掉界面，右键淬火桶结算；进度不足时淬火只会锁定进度。
6. +3/+6/+9 时三选一锻印；+10 选择大师印。
7. 耐久不满时先“补钢”；有裂痕时“合缝”或“正火”。
8. 碎裂后拾取剑胚：+ 同类型基础武器 + 记忆媒介 = 普通重铸；
   + 悔恨的发条 = 完美回溯。

## 配置（`config/forgecraft-common.toml`）

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `forging.perfect_window` | 5 | 完美区半宽 |
| `forging.good_window` | 15 | 良好区半宽 |
| `forging.heat_decay_interval` | 10 | 自然降温间隔（tick） |
| `forging.strike_cooldown` | 8 | 两次锤击最小间隔（热量由锻造炉/风箱提供） |
| `forging.simplified_forge` | false | 自动判定（无障碍模式） |
| `risk.hardcore_mode` | false | 碎裂不再掉剑胚 |
| `risk.cores_below_rank_four` | false | +4 以下也掉剑胚 |

## 数据包

- `data/forgecraft/forgecraft/materials/*.json`：材质 → tier / cap / 火候带 / 热量倍率。
- `data/forgecraft/forgecraft/rules/success_table.json`：+1..+10 的成功/裂痕/降级/碎裂概率。
- `data/forgecraft/forgecraft/rules/quench_media.json`：淬火介质修正。
- `data/forgecraft/forgecraft/rules/fuels.json`：燃料最高温度与热量倍率。
- `data/forgecraft/forgecraft/rules/mark_pools.json`：各等级可选锻印池。
- 标签：`forgeable_weapons`、`forge_fuels`、`quench_media`、`catalysts`、`forge_materials`、`repair_materials`、`memory_media`、`high_purity_ember_dust`、`signature_weapons`。

其他模组武器只需加入 `forgecraft:forgeable_weapons` 标签即可参与锻造；想自定义上限就加材质 JSON。

## 开发

| 命令 | 说明 |
| --- | --- |
| `gradlew build` | 构建模组，产物在 `build/libs/` |
| `gradlew logicTest` | 运行无外部依赖的逻辑自测（233 项断言） |
| `gradlew runClient` | 启动客户端开发环境 |
| `gradlew runServer` | 启动服务端开发环境（需要 `run/eula.txt`） |
| `gradlew runData` | 运行数据生成器（当前资源为手写） |

- Java 21，项目自带 Gradle Wrapper。
- `tools/generate_textures.py` 可重新生成物品/方块/实体纹理（需要 Pillow）。

## 目录

```text
src/main/java/com/forgecraft/
  core/       数据组件、材质/概率表、锻印与伤痕
  forge/      锻造会话与结算概率
  block/      锻造砧方块与方块实体
  menu/       菜单与网络动作包
  client/     界面与实体渲染
  event/      战斗、tooltip、附魔锁、时光旅人刷新
  entity/     时光旅人
  registry/   注册表
  data/       数据包重载监听
  item/       剑胚与签名武器
src/main/resources/            资源与数据包
src/test/java/                 逻辑自测
tools/                         开发辅助脚本
```

## 已知限制

详见 [TASKS.md](TASKS.md) 第 11、12 节。主要包括：时光旅人无商人 GUI、未实现附魔成本随锻印增长、星火结晶暂无世界生成、未做客户端实操与多人联机回归测试；风箱鼓风与淬火桶结算需要玩家右键，当前只做了服务端逻辑验证。