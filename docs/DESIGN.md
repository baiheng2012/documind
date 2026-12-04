# DocuMind 设计文档（v0.1 草案）

多租户企业文档智能问答平台：上传文档，用自然语言提问，得到带原文引用的答案。

## 1. 范围

**第一版要做**
- 租户、用户、角色（ADMIN / MEMBER）
- 上传 PDF、DOCX、TXT、Markdown
- 文档可设为全租户可见，或仅指定用户可见
- 异步解析与向量化，可查看处理状态
- 问答返回答案和引用出处；找不到依据时明确说明

**第一版不做**
- 前端界面（用 Swagger UI 演示）
- 扫描件 OCR、计费、SSO

**质量目标**
- 任何情况下不能读到其他租户或无权访问的内容（必须有自动化测试）
- 同一消息重复投递不会产生重复数据
- 检索质量和延迟有可重复的测量方法

## 2. 架构

```mermaid
flowchart LR
  U[客户端] -->|REST + JWT| API[platform-api<br/>Spring Boot]
  API --> DB[(PostgreSQL + pgvector)]
  API --> GCS[(对象存储)]
  API -->|ingestion-requests| MQ[Pub/Sub]
  MQ --> AI[ai-service<br/>Python + LangChain]
  AI -->|ingestion-results| MQ
  MQ --> API
  API -->|内部 HTTP 提问| AI
  AI --> GCS
  AI --> DB
  AI --> LLM[嵌入模型与 LLM]
```

| 组件 | 职责 | 拥有的数据 |
|---|---|---|
| platform-api | 认证、授权、租户、文档元数据、对外 API | tenants, users, documents, document_access |
| ai-service | 解析、切块、向量化、检索、生成答案 | chunks |

ai-service 不对公网开放，只接受 platform-api 的调用。

| 用途 | 本地开发 | GCP |
|---|---|---|
| 数据库 | Docker 中的 PostgreSQL + pgvector | Cloud SQL |
| 文件 | 本地目录 | Cloud Storage |
| 消息 | Pub/Sub 模拟器 | Pub/Sub |
| 运行 | Docker Compose | Cloud Run，之后练习 GKE |

## 3. 数据模型

| 表 | 主要字段 |
|---|---|
| tenants | id, name, created_at |
| users | id, tenant_id, email（唯一）, password_hash, role |
| documents | id, tenant_id, owner_id, filename, storage_path, visibility, status, error_message, created_at |
| document_access | document_id, user_id, tenant_id |
| chunks | id, tenant_id, document_id, chunk_index, page, content, embedding |

- visibility：`TENANT` 或 `RESTRICTED`
- status：`UPLOADED → PROCESSING → READY` 或 `FAILED`
- chunks 对 (document_id, chunk_index) 建唯一约束
- 向量维度由所选嵌入模型决定，第 3 阶段确定

## 4. API（v1）

| 方法与路径 | 说明 | 权限 |
|---|---|---|
| POST /api/v1/tenants | 注册租户和首个管理员 | 公开 |
| POST /api/v1/auth/login | 登录，返回 JWT | 公开 |
| POST /api/v1/users | 添加用户 | ADMIN |
| GET /api/v1/users | 列出本租户用户 | ADMIN |
| POST /api/v1/documents | 上传文档，返回 202 | 登录用户 |
| GET /api/v1/documents | 分页列出可见文档 | 登录用户 |
| GET /api/v1/documents/{id} | 查看详情和状态 | 有访问权 |
| PUT /api/v1/documents/{id}/access | 设置可见范围 | 所有者或 ADMIN |
| DELETE /api/v1/documents/{id} | 删除文档和切块 | 所有者或 ADMIN |
| POST /api/v1/questions | 提问，返回答案和引用 | 登录用户 |

租户 ID 只从 JWT 读取，绝不接受客户端在参数里传入。访问无权限的资源返回 404，避免泄露它是否存在。

## 5. 关键流程

**入库**：保存文件 → 写入 documents（UPLOADED）→ 发布请求消息 → ai-service 解析、切块、向量化、写入 chunks → 发布结果消息 → platform-api 更新状态。开始处理时 ai-service 先发一条 PROCESSING 结果消息。

**提问**：platform-api 校验 JWT → 算出该用户可访问且 READY 的文档 ID → 调用 ai-service → 按 tenant_id 和文档 ID 过滤检索 → LLM 仅根据检索内容回答 → 返回答案和引用。可访问列表为空时直接返回“没有可用资料”。

**删除**：platform-api 调用 ai-service 删除切块，成功后删除文件和元数据。

## 6. 设计决策

| 决策 | 理由 | 代价 |
|---|---|---|
| Java 与 Python 分成两个服务 | 各用擅长的生态，匹配目标职位 | 多一层网络调用和部署 |
| 用 pgvector，不用专门的向量库 | 少一个组件，权限过滤和事务简单 | 超大规模时可能需要更换 |
| 共享表 + tenant_id + 行级安全 (RLS) | 成本低；数据库层多一道防线 | 需要谨慎管理连接和事务 |
| 入库异步处理 | 解析和向量化耗时长 | 需处理重试、幂等、死信 |
| 平台自己签发 JWT（RS256） | 先掌握 Spring Security | 生产环境通常交给身份提供商 |
| 传文档 ID 列表做权限过滤 | 实现清晰，易测试 | 文档很多时需改为数据库内关联 |

**RLS 注意事项**：应用使用非表所有者的数据库账号；每个事务内用 `SET LOCAL` 设置当前租户，避免连接池串租户。注册和登录发生在租户确定之前，需要单独设计访问方式。

## 7. 里程碑

1. 设计（本文档）
2. platform-api 与测试
3. ai-service 与 RAG
4. 异步集成，Docker Compose
5. Terraform 与 GCP
6. CI/CD 与 Kubernetes
7. 安全、监控、评测
8. README、演示、简历

## 8. 待定问题

- 切块大小和重叠多少？（第 3 阶段用评测决定）
- 删除过程中某一步失败怎么办？
- 用户的访问权限在提问过程中被撤销怎么处理？
