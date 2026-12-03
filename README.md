# ForgeCraft

基于 [NeoForge](https://neoforged.net/) 的 Minecraft 1.21.1 模组：中世纪晚期的边地工坊，金属会记住每一次锤击。

- Mod ID：`forgecraft`
- 主类：`com.forgecraft.ForgeCraft`（待重建）
- 运行环境：Minecraft 1.21.1 / NeoForge 21.1.x / Java 21

## 文档

| 文档 | 内容 |
| --- | --- |
| [DESIGN.md](docs/DESIGN.md) | 世界观与背景故事。唯一设定源，不写玩法。 |
| [GAMEPLAY.md](docs/GAMEPLAY.md) | 玩法总览与文件地图（v5.19）。 |
| 玩法分册 | [工具](docs/工具.md)、[材料](docs/材料.md)、[锻打与强化](docs/锻打与强化.md)、[强化](docs/强化.md)、[势力](docs/势力.md)、[商业系统](docs/商业系统.md)、[结构](docs/结构.md)、[引导流程](docs/引导流程.md)、[配方](docs/配方.md) |

写作约定：世界观与玩法分家。设定只进 [DESIGN.md](docs/DESIGN.md)，机制只进 [GAMEPLAY.md](docs/GAMEPLAY.md) 及其分册。

## 当前状态

**代码实现已移除。** 原先的 v0.2.0 实现的是已废弃的旧玩法，已整体删除；仓库只保留 NeoForge/Gradle 脚手架（`build.gradle`、wrapper、CI、mod 元数据模板），供按 [GAMEPLAY.md](docs/GAMEPLAY.md) 的新设计重建。`gradle.properties` 的 `mod_version` 仍是 `0.2.0`，新实现开工时再定版本。旧实现见提交 `051bc8a` 及更早的历史；旧版设计文档与任务清单（DESIGN v1.2、TASKS.md）同样只在 git 历史里。

## 开发

| 命令 | 说明 |
| --- | --- |
| `gradlew build` | 构建模组，产物在 `build/libs/` |
| `gradlew runClient` | 启动客户端开发环境 |
| `gradlew runServer` | 启动服务端开发环境（需要 `run/eula.txt`） |
| `gradlew runData` | 运行数据生成器 |

- Java 21，项目自带 Gradle Wrapper。
- 现在没有源码，`gradlew build` 只打出一个空壳 jar；数据生成与逻辑自测任务随旧实现一起删除了。
- `tools/generate_textures.py` 是旧实现用的纹理生成脚本（需要 Pillow），重建时大概率要重写。

## 目录

```text
docs/                          设计文档
gradle/                        Gradle Wrapper
src/main/templates/            mod 元数据模板（构建时展开到 build/）
build.gradle                   构建脚本
gradle.properties              版本与依赖参数
tools/                         开发辅助脚本（旧实现遗留）
```
