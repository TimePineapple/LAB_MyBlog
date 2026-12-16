<template>
  <section aria-labelledby="api-heading">
    <div class="section-top"><h1 class="page-title" id="api-heading" tabindex="-1">接口参考</h1></div>
    <p class="api-intro">前端请求地址为 <code>http://localhost:8080</code>。JSON 接口成功时返回 <code>code = 0</code>，下表列出其 <code>data</code>。AI 摘要通过 SSE 逐段返回。</p>
    <div class="table-wrap" tabindex="0" role="region" aria-label="文章与岁月足迹接口">
      <table>
        <thead><tr><th scope="col">用途</th><th scope="col">请求</th><th scope="col">参数</th><th scope="col">响应</th></tr></thead>
        <tbody>
          <tr><th class="table-group" scope="rowgroup" colspan="4">文章</th></tr>
          <tr><td>文章列表</td><td><code>GET /articles</code></td><td><code>page=1&amp;size=10</code></td><td><code>{items, total, page, size}</code></td></tr>
          <tr><td>文章详情</td><td><code>GET /articles/{id}</code></td><td>路径参数 <code>id</code></td><td><code>{id, title, content, createdAt}</code></td></tr>
          <tr><td>发表文章</td><td><code>POST /articles</code></td><td><code>{title, content}</code></td><td>文章对象</td></tr>
          <tr><td>保存修改</td><td><code>PUT /articles/{id}</code></td><td><code>{title, content}</code></td><td>文章对象</td></tr>
          <tr><td>删除文章</td><td><code>DELETE /articles/{id}</code></td><td>路径参数 <code>id</code></td><td><code>null</code></td></tr>
          <tr><td>AI 摘要</td><td><code>GET /ai/articles/summarize/stream</code></td><td>查询参数 <code>articleId</code> 和 <code>length</code>，长度可选 <code>short</code> 或 <code>standard</code></td><td><code>{"text":"…"}</code> 增量事件和 <code>{"done":true}</code> 完成事件</td></tr>
        </tbody>
        <tbody>
          <tr><th class="table-group" scope="rowgroup" colspan="4">岁月足迹</th></tr>
          <tr><td>经历列表</td><td><code>GET /experiences</code></td><td>—</td><td>经历对象数组</td></tr>
          <tr><td>读取经历</td><td><code>GET /experiences/{id}</code></td><td>路径参数 <code>id</code></td><td><code>{id, year, title, category, description}</code></td></tr>
          <tr><td>添加经历</td><td><code>POST /experiences</code></td><td><code>{year, title, category, description}</code></td><td>经历对象</td></tr>
          <tr><td>保存经历</td><td><code>PUT /experiences/{id}</code></td><td><code>{year, title, category, description}</code></td><td>经历对象</td></tr>
          <tr><td>删除经历</td><td><code>DELETE /experiences/{id}</code></td><td>路径参数 <code>id</code></td><td><code>null</code></td></tr>
        </tbody>
      </table>
    </div>
    <p class="meta api-extension">封面扩展预留文章的可选字段 <code>coverUrl</code>。前端可读取图片地址。字段缺失或图片加载失败时，显示纯色封面。</p>
  </section>
</template>
