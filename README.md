# MyBlog

一个用 Vue、Spring Boot 和 MySQL 写的课程博客。可以浏览和管理文章、查看个人资料和留言，也能在「岁月足迹」按年记录经历。

## 本地启动

1. 启动 MySQL，在新环境或升级「岁月足迹」时执行 [建表脚本](sql/schema.sql)。使用自定义库时，在该库执行需要的 `CREATE TABLE` 语句。
2. 用 IntelliJ IDEA 打开 [pom.xml](pom.xml)，选择 JDK 17 或更高版本。在运行配置里设置 `MYBLOG_DB_USERNAME` 和 `MYBLOG_DB_PASSWORD`，运行 `com.myblog.MyBlogApplication`。后端默认连接 `localhost:3306/myblog`，可用 `MYBLOG_DB_URL` 覆盖。
3. 在仓库根目录执行以下命令，再打开 [本地博客](http://localhost:5173)。

```powershell
Set-Location -LiteralPath '.\myblog-face'
npm.cmd ci
npm.cmd run dev
```

后端启动后，用 [文章接口](http://localhost:8080/articles?page=1&size=10) 检查是否返回 `code: 0`。

## AI 摘要（可选）

在后端运行配置中设置 `LLM_BASE_URL`、`LLM_MODEL` 和 `LLM_API_KEY`，重启后端后即可从文章详情页生成摘要。`LLM_BASE_URL` 填写兼容 OpenAI 的 API 根地址。

### 第 14 周 · 文章知识问答

1. 在 MySQL 客户端登录后执行 [第 14 周建表脚本](sql/week14-rag.sql)。如果使用自定义库，在该库中执行脚本里的 `CREATE TABLE` 语句。
2. 后端使用同时提供聊天和 Embedding 的兼容服务。按实战材料使用智谱时，`LLM_EMBEDDING_MODEL` 默认是 `embedding-3`。在后端运行配置中填写服务地址、聊天模型及自己的 Key，确保第 12、13 周的摘要仍能运行。
3. 发表至少三篇主题不同的文章，选一个只有其中一篇记载的具体事实。启动后端后，在 PowerShell 建立索引：

   ```powershell
   Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/ai/rag/index' -ContentType 'application/json' -Body '{"scope":"all"}'
   ```

   响应的 `data.articles` 和 `data.chunks` 分别是读取的文章数和当前索引片段数。编辑文章或更换向量模型后，可以重跑同一命令。用 `SELECT COUNT(*) FROM rag_chunk;` 和 `SELECT article_id, title, LEFT(excerpt, 100) FROM rag_chunk LIMIT 1;` 检查索引。
4. 在文章详情页的「问问我的档案」提问，核对答案与可展开的来源卡。保存独特事实及正确引用、同题无检索对照、语料外问题和空索引提示的截图或录屏。另测一次诱导编造，确认答复仍基于原文或说明资料不足。记录真实调试过程和反思。

## 构建与测试

- 后端在 IDEA 的 Maven 面板运行 `package`，或在后端目录执行 `mvn package`。单独跑测试用 `mvn test`。
- 前端在 `myblog-face` 执行 `npm.cmd run build`。
- MySQL 集成测试和接口示例见 [实验与验收说明](docs/lab-verification.md)。
