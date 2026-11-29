# ForgeCraft

基于 [NeoForge](https://neoforged.net/) 的 Minecraft 1.21.1 模组：中世纪晚期的边地工坊，金属会记住每一次锤击。

- Mod ID：`forgecraft`
- 主类：`com.forgecraft.ForgeCraft`
- 代码版本：`0.2.0`
- 运行环境：Minecraft 1.21.1 / NeoForge 21.1.x / Java 21

## 文档

| 文档 | 内容 |
| --- | --- |
| [DESIGN.md](docs/DESIGN.md) | 世界观与背景故事。唯一设定源，不写玩法。 |
| [GAMEPLAY.md](docs/GAMEPLAY.md) | 玩法总览与文件地图（v5.3）。 |
| 玩法分册 | [工具](docs/工具.md)、[材料](docs/材料.md)、[锻打与强化](docs/锻打与强化.md)、[势力](docs/势力.md)、[商业系统](docs/商业系统.md)、[结构](docs/结构.md)、[引导流程](docs/引导流程.md) |

写作约定：世界观与玩法分家。设定只进 [DESIGN.md](docs/DESIGN.md)，机制只进 [GAMEPLAY.md](docs/GAMEPLAY.md) 及其分册。

## 当前状态

仓库中的代码是 v0.2.0，实现的是已废弃的旧玩法，仅作参考；后续按 [GAMEPLAY.md](docs/GAMEPLAY.md) 的新设计整体重构。旧版设计文档与任务清单（DESIGN v1.2、TASKS.md）见 git 历史。

## 开发

| 命令 | 说明 |
| --- | --- |
| `gradlew build` | 构建模组，产物在 `build/libs/` |
| `gradlew logicTest` | 运行无外部依赖的逻辑自测 |
| `gradlew runClient` | 启动客户端开发环境 |
| `gradlew runServer` | 启动服务端开发环境（需要 `run/eula.txt`） |
| `gradlew runData` | 运行数据生成器 |

- Java 21，项目自带 Gradle Wrapper。
- `tools/generate_textures.py` 可重新生成物品/方块/实体纹理（需要 Pillow）。

## 目录

```text
src/main/java/com/forgecraft/
  core/       数据组件与规则表
  forge/      锻造结算逻辑
  block/      方块与方块实体
  menu/       菜单与网络包
  client/     界面与渲染
  event/      游戏事件
  entity/     实体
  registry/   注册表
  data/       数据包重载
  item/       物品实现
src/main/resources/            资源与数据包
src/test/java/                 逻辑自测
docs/                          设计文档
tools/                         开发辅助脚本
```
