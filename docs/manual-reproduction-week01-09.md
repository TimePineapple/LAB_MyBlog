# MyBlog 第 1–9 周纯手动复现指引

## 从哪里开始

| 你要复现什么 | 操作路径 |
| --- | --- |
| 从零逐周实做，采集每周证据 | 在资源管理器建一个单独的学习目录，例如 `C:\develop\MyBlogLab`。Week01 新建 `myblog` 后端，Week02–08 始终在这份工程上接着做。Week09 在同级新建 `myblog-face`。每周跑通、截图、保留提交，再进入下一周。首次用 Git 时在后端目录初始化。至少分别保存 Week01 和 Week02 的版本，Week03 的 diff 才能看出新增身份字段的变化。 |
| 用现成代码快速跑通，检查最终效果 | IDEA 打开 `C:\develop\WEB_Programming\.MyBlog\pom.xml`，按 Week06 配本地实验库，手动执行 `sql/schema.sql` 的两段建表语句。按 Week08 验证文章 API，再按 Week09 启动现有的 `C:\develop\WEB_Programming\myblog-face`。Week01 的空项目、Week02 的旧 JSON、Week04 的内存清空和 Week05 的重构前基线，按各周在学习副本里补做。 |

- **统一操作台** IDEA 写 Java、运行 `com.myblog.MyBlogApplication`。浏览器用 `F12 → Network → 刷新 → 选中请求 → Headers / Response`。Apifox 或 Postman 新建 HTTP 请求，选方法、填完整 URL。POST/PUT 在 `Body → raw/JSON` 填正文，检查 `Content-Type: application/json`。MySQL 用 Navicat 或 Workbench 的查询窗口执行 SQL。
- **运行方式** 保存后在 IDEA 停止旧进程，再点主类旁的绿色运行按钮。后端默认 `http://localhost:8080`，下文 API 只写路径，发请求时加上该前缀。`{id}` 一律换成自己刚拿到的数字。前端另开 PowerShell，按第 9 周逐条执行命令。
- **留证据** 先保存基线，再动代码或数据。每周保存真实请求、响应、日志或截图。课程要求 AI 记录时，自己先写猜想，再记实际提问、采纳或拒绝的建议、复测结果。补做按实际日期记录。

## Week01 · 让后端回答第一个请求

1. 在 PowerShell 执行 `java -version`，确认 JDK 17 或以上。用独立 Maven 时执行 `mvn -version`。如果系统没有 `mvn`，可在 IDEA 使用 Bundled Maven。将 Project SDK 和运行配置的 JDK 都设置为本周使用的版本。
2. IDEA → `File → New → Project → Spring Boot`。选 Maven、Java、Jar、Java 17、Spring Boot 3.x，Group 和 Package 都填 `com.myblog`，Artifact 填 `myblog`，依赖只选 **Spring Web**。生成后，如果主类名是 `MyblogApplication`，在 IDEA 用 `Refactor → Rename` 设为 `MyBlogApplication`。也可以在课程给出的 Spring Initializr 入口用同样选项生成 ZIP，再解压、用 IDEA 打开 `pom.xml`。以现有整合工程为版本参考时，Boot 父项目版本是 `3.5.6`。
3. 先运行空工程。看到 Tomcat 在 8080 启动及 `Started MyBlogApplication` 后，打开 `http://localhost:8080/`，预期 404。现有 `.MyBlog` 带 `static/index.html`，它的根路径会显示操作页。这张 404 截图应在空骨架阶段取。
4. 在 `src/main/java/com/myblog/controller/HelloController.java` 声明 `package com.myblog.controller`，为类加 `@RestController`。添加两个返回 `String` 的方法，分别用 `@GetMapping("/hello")` 和 `@GetMapping("/me")`。`/hello` 返回含本人姓名的问候，`/me` 返回本人写的一段简介。两项都在浏览器打开一次，检查状态和响应体。
5. 按讲义做两个小实验：把 `/hello` 的映射临时改为 `/helloworld`，重启后访问旧路径，记录 404。恢复后再临时移除 `@RestController`，重启观察，随后恢复注解并确认 200。一次只改一处。

**验收证据** 启动日志、两条个性化响应、`GET /hello` 的 Network 状态 200。用自己的话写清浏览器发 GET → Tomcat 收到 8080 的请求 → Spring 调用 `HelloController` → 返回值成为响应体 → 浏览器显示。 [Week01 实验指导](../../01/lab01.docx)

## Week02 · 从字符串升级为 JSON

1. 先截取 Week01 的 `/me` 文本和响应头。在 `model/BlogProfile.java` 建一个普通类，声明三个 `public String` 字段 `name`、`owner`、`message`。在控制器加 `GET /profile`，方法返回 `BlogProfile`，实例化并填入自己的值。若把资料接口移到 `ProfileController`，确保原处的对应映射已迁出。
2. 在 `model/MeResponse.java` 声明 `name`、`owner`。修改原 `GET /me` 方法的返回类型和方法体，构建并返回该对象。`/hello` 继续返回文本。重启，在 Network 对照 `/me` 的改前改后响应，并检查 `/profile` 的 `Content-Type` 包含 `application/json`。
3. 在本周代码上依次做三次实验。每次重启、重新请求 `/profile`、保存现象、恢复原代码再做下一项。

| 临时改动 | 观察什么 |
| --- | --- |
| 方法返回 `String`，例如 `name=MyBlog, owner=Student` | 可能仍是 200，正文是文本。对照恢复后可解析的 JSON 对象。 |
| 把 `@RestController` 换成 `@Controller`，省略 `@ResponseBody` | Spring 进入视图处理。记录实际响应，状态随视图配置变化。 |
| 把 `message` 字段改为 `note`，同步改控制器赋值 | JSON key 随之变为 `note`，恢复后重新出现 `message`。 |

**验收证据** 三字段 `/profile`、JSON 响应头、`/me` 前后对比和三条 `ai-log.md` 实验记录。 [Week02 实验指导](../../02/lab02.docx)

## Week03 · 用真实资料表达身份

1. 在 `model/PersonalProfile.java` 声明 `blogName`、`owner`、`introduction`、`interests`、`vision` 五个字符串字段。在同一工程把 `/profile` 改为返回 `PersonalProfile`，填真实、具体的内容。让 `/me` 的姓名、博客名和简介取自同一份资料，例如控制器里先通过 `createProfile()` 组装，再在两个方法中复用。
2. 打开 `/hello`、`/me`、`/profile` 检查输出。找一位同学只看 `/profile` JSON，问他认不认得出是谁、依据哪个字段。记录实际回答，按需改一个字段再复测。
3. 在自己的学习后端目录执行 `git status --short`、`git diff`。如目录还未初始化，执行 `git init`，确认远程仓库属于自己。新建一个空 GitHub 仓库后用 `git remote add origin <仓库地址>` 绑定。用 IDEA Commit 窗口只勾选本周的源码改动（新文件也要勾选），提交信息可用 `Week03: MyBlog knows who I am`。运行 `git log -1 --oneline`，已有上游时用 `git push`，首次推送用 `git push -u origin HEAD`，去 GitHub 的提交历史点开该条提交。

**验收证据** 五字段 JSON、识别测试记录、仓库链接和真实 commit 哈希。当前 `.MyBlog` 的 `d609f0c` 是现有整合后端的回退点，Week03 证据应来自本周实际做出的变更。 [Week03 实验指导](../../03/lab03.docx)

## Week04 · 接收留言并体验内存丢失

1. 新建 `model/MessageRequest.java`，用 `public String content` 接收 JSON。新建 `model/Message.java`，声明 `Long id`、`String content`，补 getter/setter。这条复现路径从 Week04 就给每条留言分配自增内存 ID，便于 Week05 保持完全相同的接口。讲义最短示例也可用从 0 开始的列表下标。
2. 新建 `controller/MessageController.java`，标 `@RestController`，保留 `List<Message> messages = new ArrayList<>()` 和 `long nextId = 1`。在 `@PostMapping("/messages")` 的方法上用 `@RequestBody MessageRequest request` 接收请求，创建 `Message`、赋 `id` 和 `content`、放入列表并返回。教学实验阶段先保留未校验输入的行为，便于观察键名错误。
3. 加 `@GetMapping("/messages")` 返回列表，加 `@GetMapping("/messages/{id}")` 用 `@PathVariable("id") Long id` 取值。用 `id.equals(message.getId())` 在列表中查找，没找到就用 `ResponseStatusException(HttpStatus.NOT_FOUND, "message not found")`。分别 POST `{"content":"Hello, MyBlog"}` 和 `{"content":"第二条留言"}`，GET 全部，再取 POST 返回的其中一个真实 ID 查单条。保存结果后彻底停止并重新运行，GET 列表应变为 `[]`。这份 List 随 JVM 进程退出而消失。

| 要复现的现象 | 手动操作与恢复 |
| --- | --- |
| 缺少或写错 Content-Type | 用 raw 文本发送正确的 JSON 字符串，手工把 `Content-Type` 改成 `text/plain`，避免客户端补上 JSON 头。观察 415 等实际结果，改回 JSON 后重发。 |
| 键名对不上 | 正确 JSON 头下发送 `{"text":"hello"}`。早期未校验版通常返回 200 且 `content` 为 null，某些 Jackson 配置会直接拒绝未知属性。恢复为 `content` 后重发。整合版会因校验返回 400。 |
| 方法错误与路径错误 | 仅注册 POST 时，发 `GET /messages` 可观察 405。列表已注册时，改发 `PUT /messages` 复现 405。发 `POST /message-typo` 复现 404。最后用正确方法和路径再发一次。 |

**验收证据** 两条留言的 POST 请求和响应、列表和单条、重启前后两张图、三项故障记录。 [Week04 实验指导](../../04/lab04.docx)

## Week05 · 分层重构，保留接口行为

1. 从空的内存进程启动 Week04 版。按顺序 POST 同样的两条固定内容，GET 列表，再 GET 第一条真实 ID。保存每条的状态码和完整 JSON，提交或复制此时的代码。
2. 新建 `repository/MessageRepository.java`，声明 `Message save(Message message)`、`List<Message> findAll()`、`Optional<Message> findById(Long id)`。新建带 `@Repository` 的 `InMemoryMessageRepository` 实现。把 Week04 的 List 和 `nextId` 移进去。`save()` 分配 ID 后追加并返回，`findAll()` 按原顺序返回，`findById()` 找不到时返回 `Optional.empty()`。
3. 新建带 `@Service` 的 `service/MessageService.java`，通过构造器注入 `MessageRepository`。`create()` 把 `MessageRequest.content` 变成 `Message` 再 `save()`，`list()` 和 `findById()` 分别委托仓库。Controller 构造器注入 `MessageService`，保留原路由、状态码和响应 JSON。删除控制器中的 List、ID 分配和查找循环。若以课程 TXT 为模板，先对齐自己 Week04 的响应字段、状态码和验证行为。本路径的时间字段在 Week06 再加。
4. 重启重构版，按第 1 步的原顺序发完全相同的请求，逐条比对状态码、字段、ID、正文和列表顺序。临时注释 `MessageService` 的 `@Service`，停止再运行，保存“找不到 `MessageService` Bean”的启动错误。恢复注解并重跑原请求。

**验收证据** 重构前后响应、目录或代码截图、缺 Bean 的日志、链路图 `HTTP → MessageController → MessageService → MessageRepository → InMemoryMessageRepository`。 [Week05 实战教程](../../05/Week%2005%20实战教程.docx)

## Week06 · 把留言存到 MySQL

1. 在 MySQL 客户端连接自己的本地 MySQL，打开新查询窗口。首次使用时先确认 MySQL Server 已安装并启动，Navicat 或 Workbench 负责连接它。用独立实验库隔离本次数据。学习路径先建 `message`。现有整合版要跑文章时，将 [`schema.sql`](../sql/schema.sql) 的两段 `CREATE TABLE` 复制到实验库执行，并跳过脚本开头指向 `myblog` 的 `CREATE DATABASE / USE`。已存在同名表时先用 `SHOW CREATE TABLE` 确认结构。

   ```sql
   CREATE DATABASE IF NOT EXISTS myblog_lab DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   USE myblog_lab;
   CREATE TABLE IF NOT EXISTS message (
       id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
       content VARCHAR(1000) NOT NULL,
       created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
   );
   SHOW CREATE TABLE message;
   ```

2. 从零做时，在 `pom.xml` 添加 MyBatis-Plus `3.5.17` 和 `com.mysql:mysql-connector-j`（`runtime`）。Boot 3.x 用 `com.baomidou:mybatis-plus-spring-boot3-starter`。课程第 6 周操作表里的 `boot4` starter 对应 Boot 4。IDEA 右侧 Maven 面板点 Reload。
3. 在 `src/main/resources/application.properties` 配置数据源占位符以及下划线映射。现有整合工程已经包含这些项，直接去 `Run → Edit Configurations → MyBlogApplication → Environment variables` 填值即可。`MYBLOG_DB_URL` 用 `jdbc:mysql://localhost:3306/myblog_lab?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai`，用户名和密码填写自己的本地账户。

   ```properties
   spring.datasource.url=${MYBLOG_DB_URL}
   spring.datasource.username=${MYBLOG_DB_USERNAME}
   spring.datasource.password=${MYBLOG_DB_PASSWORD}
   mybatis-plus.configuration.map-underscore-to-camel-case=true
   logging.level.com.myblog.mapper=DEBUG
   ```

4. 给 `Message` 加 `@TableName("message")`，给 `id` 加 `@TableId(type = IdType.AUTO)`，添加 `LocalDateTime createdAt` 与 getter/setter，可用 `@TableField("created_at")` 显式映射。建 `mapper/MessageMapper.java`，标 `@Mapper` 并 `extends BaseMapper<Message>`。建 `@Repository` 的 `DbMessageRepository`，构造器注入 Mapper：`save()` 调 `insert()` 后返回带自增 ID 的对象，若时间由数据库默认列生成，通过该 ID 再查一次拿到数据库时间。`findAll()` 按 `id` 升序查。`findById()` 用 `Optional.ofNullable(mapper.selectById(id))`。去掉内存实现的组件注解，使 Spring 只装配数据库实现。
5. 为下一周连续性定下接口：在学习版给留言 POST 加 `@ResponseStatus(HttpStatus.CREATED)`，记录此时的 **201** 和单条 GET 的 200。可另加对空白和超过 1000 字符的校验，再采集 Week07 的连续性基线。这是 Week06 完成后的协议调整，Week05 的前后对照仍用原响应。
6. 启动后依次手动验证：POST `{"content":"week06-restart-你的标记"}`，记录响应 ID。在 SQL 窗口执行 `INSERT INTO message (content) VALUES ('week06-direct-你的标记');`，提交事务（若客户端关闭自动提交），再 GET 列表验证直插行可见。停止整个 Java 进程再启动，用 POST 得到的 ID 回读，比较 `id`、`content` 和 `createdAt`。整合版的 GET 列表返回分页对象，可加 `?keyword=week06-direct` 定位。

**验收证据** 建表 SQL、POST 响应含数据库 ID、直插与 HTTP 回读、彻底重启后的同 ID 回读。连不上时先查 MySQL 进程和端口，出现 `Access denied` 查运行配置里的账号权限，`Unknown database` 查 JDBC 库名。 [Week06 纯操作清单](../../06/实战6步骤.docx)

## Week07 · 搜索、分页和空结果

1. 先验证 Week06 的持久化，保存 POST 和详情响应作基线。精确复现 10 条矩阵时，新建另一个空验收库和同结构 `message` 表，更新 JDBC 库名，只运行一次 [`seed-messages.sql`](../sql/seed-messages.sql) 的 `INSERT`，跳过脚本中的 `USE myblog`。执行 `SELECT COUNT(*) FROM message;` 和 `SELECT COUNT(*) FROM message WHERE content LIKE '%hello%';`，分别核对 10 和 3。沿用已有数据时，先用 SQL 得到实际总数和命中数，再写预期。进入 Week08 时继续使用本周验收库和这批数据。
2. 在 `pom.xml` 增加与 MyBatis-Plus 同版本的 `com.baomidou:mybatis-plus-jsqlparser`。在 `config/MybatisPlusConfig.java` 用 `@Configuration` 和 `@Bean` 注册 `MybatisPlusInterceptor`，调用 `addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL))`。记录 `logging.level.com.myblog.mapper=DEBUG` 下的 SQL。
3. 在 `dto/PageResult.java` 声明 `PageResult<T>(List<T> items, long total, long page, long size)`，从分页结果的 `records`、`total`、`current`、`size` 赋值。在 `MessageRepository`、`DbMessageRepository` 和 `MessageService` 接通 `search(keyword,page,size)`。DB 实现用同一个 `LambdaQueryWrapper` 给非空关键词加 `like(Message::getContent, keyword)`，按 `createdAt DESC, id DESC` 排序，用 `selectPage(new Page<>(page,size), wrapper)` 取结果。学习版仍编译内存实现时，给它补同样的 `search(...)` 签名。本周验收只通过已注册的 `DbMessageRepository` 走 MySQL。
4. 把原 `GET /messages` 改为读取可选 `keyword`，`page` 默认 1、`size` 默认 5，返回 `PageResult`。保留 POST 和详情。IDEA 重启后按表逐条发。中途不要新增留言，POST 放最后。

| 顺序 | 请求 | 10 条种子下的预期 |
| --- | --- | --- |
| 1 | `GET /messages?keyword=hello` | 3 条，`total=3`，逐条含 `hello` |
| 2 | `GET /messages?keyword=dragon` | 200，`items=[]`，`total=0` |
| 3 | `GET /messages?page=1&size=5` | 前 5 条，`total=10` |
| 4 | `GET /messages?page=2&size=5` | 另外 5 条，ID 与上一页无重叠，`total=10` |
| 5 | `GET /messages?page=99&size=5` | `items=[]`，`total=10` |
| 6 | `GET /messages?keyword=hello&page=1&size=2` | 2 条，`total=3` |
| 7 | `GET /messages?keyword=hello&page=2&size=2` | 剩 1 条且仍含 `hello`，`total=3` |
| 8 | `POST /messages` → `GET /messages/{id}` | 201 创建 → 200 回读同一条，与 Week06 基线一致 |

拿第 3 项截图，控制台应看到计数 SQL `COUNT` 和分页 SQL `LIMIT`。做讲义的对照时，在副本暂时撤掉分页 Bean，重启、重发同一条请求，观察 `LIMIT` 消失和返回行数变化。恢复 Bean，再验一次。无匹配或超出页码时，MyBatis-Plus 可能只发 COUNT。

**验收证据** 八项请求的实际结果与 SQL 截图。 [Week07 实战教程](../../07/Week%2007%20实战教程.docx) · [IDEA 现成请求](../requests-week07.http)

## Week08 · 文章生命周期与响应契约

1. 在 **实际 Week07 运行版** 请求 `GET /messages?keyword=hello&page=1&size=5` 和 `GET /profile`。保存 URL、留言 `total` 和完整资料响应。这是文章代码加入前的基线。然后提交或复制后端。
2. 用同一个 MySQL 库建 `article` 表，定义 `id BIGINT AUTO_INCREMENT PRIMARY KEY`、`title VARCHAR(200) NOT NULL`、`content TEXT NOT NULL`、`created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP`。可直接用 [`schema.sql`](../sql/schema.sql) 里 `article` 的整段 DDL。新建 `model/Article.java` 和 `mapper/ArticleMapper.java`，按 Week06 模式映射字段、配置自增 ID、继承 `BaseMapper<Article>`。
3. 新建 `dto/Result.java`，固定 `code`、`message`、`data` 三个字段。成功签名可用 `Result.ok(data)`，返回 `code:0` 和 `message:"ok"`。错误用 `Result.fail(code,message)`，`data` 为 `null`。列表在 `data` 内放 Week07 的 `PageResult`。
4. 新建 `service/ArticleService.java`，构造器注入 `ArticleMapper`。创建时校验标题和正文，写入并返回自增 ID。详情找不到就抛 `NoSuchElementException`。更新先取原文章，只更新请求给出的标题或正文。删除时检查影响行数，为 0 则抛同样异常。搜索对标题或正文做 `LIKE`，按创建时间和 ID 排序后分页。整合版可参考 `dto/ArticleCreateRequest.java`、`dto/ArticleUpdateRequest.java` 的输入范围。
5. 新建 `controller/ArticleController.java`，类上用 `@RequestMapping("/articles")`，方法依次接 `POST`、两个 `GET`、`PUT`、`DELETE`。新建一个 `@RestControllerAdvice`，捕获 `NoSuchElementException` 后用 `ResponseEntity.status(404).body(Result.fail(404, ex.getMessage()))`。参数错误可用 `ResponseEntity.badRequest()` 包同样结构。这样 Network 里是 HTTP 404，JSON 的 `code` 同时是 404。只返回 `Result.fail(...)` 会漏掉 HTTP 状态设置。

| 顺序 | 在 HTTP 客户端手动发 | 核对 |
| --- | --- | --- |
| 1 | `POST /articles`，`{"title":"week08-demo 初稿","content":"正文第一版"}` | HTTP 200、`code=0`、`data.id`，抄下真实 ID |
| 2 | `GET /articles/{id}` | `data.title`、`data.content` 与第 1 步一致 |
| 3 | `GET /articles?keyword=week08-demo&page=1&size=5` | `data.items` 含此文，`data.total` 符合命中数 |
| 4 | `PUT /articles/{id}`，`{"title":"week08-demo 修订稿"}`，随后再 GET 同 ID | 标题更新、正文仍是第一版 |
| 5 | `DELETE /articles/{id}`，随后再 GET 同 ID | 只删除第 1 步创建的实验文章。DELETE 200 且 `data=null`，GET 为 404，错误也含三字段 |
| 6 | 重发开工前的留言和资料请求 | 同样的关键词和分页下 `total` 相同，`/profile` 响应一致 |

**验收证据** 发布、读取、搜索、修订、删除及错误 JSON。附真实 Week07 和 Week08 的前后证据。直接从整合版起步时，可以留两次文章操作前后的回归响应，课程要求的开发前基线按逐周路径另取。 [Week08 实战教程](../../08/实战%208.docx) · [IDEA 现成请求](../requests-week08.http)

## Week09 · 用 Vue 读取并展示真实文章

### 1. 启动后端并记下 API 的真实内容

启动 Week08 后端，发 `GET /articles?page=1&size=10`。用 `POST /articles` 将验收库补到至少三篇可辨认的样例，例如 `Week09-A 手动联调`、`Week09-B 我的兴趣`、`Week09-C 路由验证`，正文也各不相同。重新 GET 同一页，记下至少三个真实标题、ID、成功 `code` 和数组路径。预期列表在 `body.data.items`，单篇在 `body.data`。先保留 Week08 后端提交或副本，再开始接前端。

### 2. 准备和启动前端

在 PowerShell 运行 `node -v` 和 `npm.cmd -v`。现有 `package-lock.json` 中 Vite 8 要求 Node `^20.19.0 || >=22.12.0`，用符合条件的版本。`npm.cmd` 直接调用 Windows 命令入口。 若系统找不到 Node，按课程说明安装 Windows 版 Node.js，保留加入 PATH 的安装选项。安装后重新打开 PowerShell，再检查两条命令。

从零做时，在后端的父目录运行以下命令。若脚手架提示自动安装或启动，可选择手动完成后续命令。

```powershell
Set-Location -LiteralPath 'C:\develop\MyBlogLab'
npm.cmd create vite@latest myblog-face -- --template vue
Set-Location -LiteralPath '.\myblog-face'
npm.cmd install
npm.cmd install vue-router@4
npm.cmd run dev
```

使用现有前端时，打开 `C:\develop\WEB_Programming\myblog-face`。依赖未装齐时执行 `npm.cmd ci`，再执行 `npm.cmd run dev`。打开 `http://localhost:5173/`。现有工程固定了端口，若占用，先结束自己此前启动的 Vite 实例。若另选端口，后端允许的来源也要同步。

### 3. 逐个文件接起来

| 文件 | 手动操作 |
| --- | --- |
| `src/api.js` | 写一个原生 `fetch` 小函数，读取 `response.json()`，检查 `response.ok` 和 `body.code === 0`，成功返回 `body.data`，失败抛错。`fetchArticles()` 请求 `http://localhost:8080/articles?page=1&size=10`，`fetchArticle(id)` 请求 `http://localhost:8080/articles/${encodeURIComponent(id)}`。列表 URL 必须与手工对照的页码、每页条数一致，省略时后端默认只返回 5 条。 |
| `src/views/ArticleList.vue` | 在 `<script setup>` 创建 `ref([])`、`loading`、`error`，用 `onMounted()` 调 `fetchArticles()`，把结果的 `items` 赋给列表。模板用 `v-for` 和 `:key="article.id"` 渲染，每个标题使用 `RouterLink` 指向 `/articles/真实ID`。给加载、空列表和失败分别留提示。 |
| `src/views/ArticleDetail.vue` | 用 `useRoute()` 读取 `route.params.id`，在挂载时调用 `fetchArticle(id)`，用插值渲染 `title` 和 `content`。正文可加 `white-space: pre-wrap` 保留换行，增加回到 `/` 的 `RouterLink`。失败时显示后端消息。 |
| `src/router.js` | 导入上面两个页面，用 `createRouter({ history: createWebHistory(), routes: [...] })` 注册 `/` 和 `/articles/:id`。 |
| `src/main.js`、`src/App.vue` | `main.js` 导入路由后调用 `createApp(App).use(router).mount('#app')`。`App.vue` 清掉模板的欢迎组件，在模板放 `<RouterView />`。保留根 HTML 的 `id="app"`。 |
| 后端 `config/CorsConfig.java` | 在 `com.myblog.config` 中写 `@Configuration` 类，实现 `WebMvcConfigurer.addCorsMappings`。给 `/articles` 和 `/articles/{id}` 允许 `allowedOrigins("http://localhost:5173").allowedMethods("GET")`，改后重启 Java。改标题的请求在 HTTP 客户端发。若使用了 Vite 代理，在记录里写实际走的 URL 和为什么浏览器请求同源。 |

资料提供了逐文件示例和成品源码，可在同一个工作区并排打开参照。开发工具显示 200 但页面为空时，先确认 `Response` 里数组在 `body.data.items`，再确认 helper 已返回 `body.data`，组件只再取一次 `.items`。HTTP 客户端正常、网页请求被拦截时，看 Console 中的来源，核对 `localhost`、`127.0.0.1` 和端口，并在 Network 查看 `Access-Control-Allow-Origin`。

### 4. 完成两项核心证明

1. **真实数据对应**。浏览器打开 5173，按 `F12 → Network → Fetch/XHR`，刷新首页，点开 `/articles?page=1&size=10`。对比同页返回的全部标题、顺序和条数，截图保留页面、URL、HTTP 200 和 Result 响应。点一篇进入详情，在 Network 找 `GET /articles/{id}`，核对 URL ID、标题、正文和换行。再试页面返回、浏览器后退、直接打开详情 URL。
2. **改后端，刷新即变化**。选一篇位于首页的实验文章，记下原标题和 ID。用 HTTP 客户端发 `PUT /articles/{id}`，Body 填 `{"title":"week09-只为取证的标题"}`。先看到 API 的更新结果，再刷新页面截图，随后用同一接口恢复原标题并再次刷新。检查列表与详情仍对应。
3. **补交理解和反思**。给真实 Result 标出 `body.code`、`body.data.items` 和详情的 `body.data`。画出 `ArticleList.vue → api.js/fetch → 8080 → Result → items → 页面`。写几句前后端各负责什么，补 CORS 记录、一次真实调试、完成一处个人化（例如配色或空状态文案），并重测列表和详情。用不存在的 ID 检查失败提示，必要时用浏览器限速观察加载态。

**验收证据** 前端源码、真实 API 响应、列表/详情及两条 Network 截图、标题改前改后记录、数据流图和反思。 [Week09 更新版](../../09/实战09更新20261118.docx) · [第 9 周原实验指导](../../09/lab09.docx) · [第 9 周逐文件操作](../../09/实战9修改文件操作步骤/实战9修改文件操作步骤) · [现有前端源码](../../myblog-face/src) · [第 9 周验收材料](../../09/提交材料/验收与反思.md)

前八周最后按课程确认表逐项打勾，每周三项都留有证据再记达标。文中的状态码、条数和截图项目供手动核对，实际结果以你运行时得到的响应为准。 [前八次核心任务确认表](../../MyBlog_前八次实战核心任务确认表.docx)
