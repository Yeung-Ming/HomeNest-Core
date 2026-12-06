# 多模块改造后的 Git 收编说明

## 背景

原 `HomeNest-Core` 是单模块 Spring Boot 工程，git 仓库根在 `HomeNest-Core/` 内。
现重构为多模块工程，需要把新出现的 `Service` 模块和父模块一并纳入 git，并把
`feat/v2` 分支 force 推到远端。

## 最终目录结构

```
HomeNest/                              ← git 仓库根（.git 在这里）
├── pom.xml                            ← 父 POM（packaging=pom，modules = HomeNest-Core + Service）
├── .gitignore
├── data/
│   └── homeset_db.db                  ← 运行时 SQLite 数据库（已提交）
├── doc/
│   └── multi-module-git-migration.md
├── HomeNest-Core/                     ← 子模块 Core
│   ├── pom.xml
│   └── src/...
└── Service/                           ← 子模块 Service
    ├── pom.xml
    └── src/...
```

## 远端分支状态

| 分支     | 提交      | 说明                          |
|----------|-----------|-------------------------------|
| `feat/v2` | `e5eab66` | 多模块结构（本次推送）        |
| `master`  | `5af0f13` | 旧单模块 v1（保持不变）       |

远端仓库：`git@github.com:Yeung-Ming/HomeNest-Core.git`

## 本次执行的操作（命令记录）

```bash
# 1. 更新父级 .gitignore，忽略 IDE 配置（.idea/、.openidea/），
#    保留 target/ 等已有忽略，不忽略 data/ 与 *.db（数据库文件按要求提交）

# 2. 把 git 仓库根从 HomeNest-Core/ 上移到父目录 HomeNest/
mv HomeNest-Core/.git .git

# 3. 暂存全部改动（git 自动识别核心文件为 rename 到 HomeNest-Core/）
git add -A

# 4. 提交多模块结构
git commit -m "chore: 重构为多模块工程（父模块 + Core + Service）"

# 5. force 推送到远端 feat/v2（远端原本没有该分支，等于新建）
git push -u --force-with-lease origin feat/v2
```

提交历史：

```
e5eab66 (feat/v2)  chore: 重构为多模块工程（父模块 + Core + Service）
5af0f13 (master)   v1
```

## 注意事项

1. **数据库文件已入库**：`data/homeset_db.db`、`HomeNest-Core/src/main/resources/data/homeset_db.db`
   均已提交。`src/main/resources/static/homeset_db.db`（旧位置）已不在仓库中，DB 已迁移到 `data/`。

2. **force-push**：本次 `feat/v2` 是用 `--force-with-lease` 推送的，远端原本不存在该分支，
   故不会影响 `master`。后续若需再次覆盖该分支，可用
   `git push --force-with-lease origin feat/v2`。

3. **克隆 / 构建**：仓库根现在是父工程，需在 `HomeNest/` 目录下用 Maven 构建多模块 reactor：
   ```bash
   mvn clean package        # reactor 会按依赖顺序先构建 Service，再构建 Core
   ```

4. **Maven 结构提示（尚未处理）**：子模块 `HomeNest-Core`、`Service` 目前仍各自
   `parent` 到 `spring-boot-starter-parent`（版本分别为 4.1.1、4.2.0，不一致），
   父 POM 的 `<dependencyManagement>` 实际未被子模块继承。若后续需要统一依赖管理，
   可将子模块的 `<parent>` 改为 `com.github.yeungluhyun:HomeNest:1.0-SNAPSHOT`，
   并统一 Spring Boot 版本。

5. **IDE 配置不入库**：`.idea/`、`.openidea/`、`target/` 等已在 `.gitignore` 中忽略。
