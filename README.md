# ForgeCraft

基于 [NeoForge](https://neoforged.net/) 的 Minecraft 1.21.1 模组：在中世纪晚期的工坊里，用火候、锤击与淬火把武器锻造成有记忆、会成长、也可能碎裂重生的伙伴。

- Mod ID：`forgecraft`
- 主类：`com.forgecraft.ForgeCraft`
- 版本：`0.1.0`
- 设计基线：[DESIGN.md](DESIGN.md)；任务与实现状态：[TASKS.md](TASKS.md)

## 已实现内容（v0.1.0）

### 锻造砧

- 5 个等级：粗铁砧（+3）、精钢砧（+5）、矮人砧（+7）、陨铁砧（+9）、龙焰砧（+10）。
- 有效锻造上限 = min(砧等级, 材质上限)；材质上限由数据包驱动。
- 6 个槽位：武器/剑胚、燃料、催化剂、淬火介质、辅助材料、记忆媒介。
- 完整锻造循环：点燃 → 鼓风/锤击（时机条）→ 淬火结算 → 选印。
- 热量/进度/品质/裂痕/手感全部服务端结算，客户端只负责显示与提交读数。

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

- 材料：钢锭、深岩钢锭、余烬尘、高纯余烬尘、淬火油、血淬瓶、龙焰精华、星火结晶、碎铁。
- 签名武器：余烬之刃、守墓人、审判者、银针（均为侧向升级，带固有印）。
- 锻造锤、剑胚、悔恨的发条。
- 中英文语言文件、物品/方块模型与自绘纹理。

## 玩法速览

1. 合成 `粗铁砧`（8 铁锭 + 1 铁块），放在地上右键打开。
2. 放入满耐久的武器（剑/斧/锤）、燃料（煤/木炭/烈焰棒…），可选淬火介质。
3. 点“点燃锻炉”开始；点“鼓风”加火候，点“锤击”在指针进入金色区域时出手。
4. 进度 ≥100% 时点“淬火”结算；进度不足时淬火会锁定进度，下次继续。
5. +3/+6/+9 时三选一锻印；+10 选择大师印。
6. 耐久不满时先“补钢”；有裂痕时“合缝”或“正火”。
7. 碎裂后拾取剑胚：+ 同类型基础武器 + 记忆媒介 + 燃料 = 普通重铸；
   + 悔恨的发条 = 完美回溯。

## 配置（`config/forgecraft-common.toml`）

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `forging.perfect_window` | 5 | 完美区半宽 |
| `forging.good_window` | 15 | 良好区半宽 |
| `forging.heat_decay_interval` | 10 | 自然降温间隔（tick） |
| `forging.strike_cooldown` | 8 | 两次锤击最小间隔 |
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

详见 [TASKS.md](TASKS.md) 第 11 节。主要包括：时光旅人无商人 GUI、未实现附魔成本随锻印增长、星火结晶暂无世界生成、未做客户端实操与多人联机回归测试。
