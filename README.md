# TCM Diagnosis Knowledge Graph & Clinical Simulation Workstation (望闻问智)

[English](#english) | [中文说明](#中文说明)

---

<a id="english"></a>
## Overview (English)

**TCM Diagnosis Knowledge Graph (望闻问智)** is a knowledge-graph-driven clinical syndrome differentiation inference engine and virtual four-diagnosis training workstation for Traditional Chinese Medicine (TCM).  
Constructed from **398 clinical electronic medical records** via entity extraction, manual review, and terminology standardization, the underlying Neo4j knowledge graph encodes **632 symptom nodes, 53 syndrome-element (证素) nodes, and 16,230 weighted association rules**.

### Core Architecture

```mermaid
flowchart LR
    A["398 Medical Records & Terminology Matrix"] --> B["Entity Extraction & Normalization"]
    B --> C["Neo4j Knowledge Graph
632 Symptoms · 53 Elements · 16,230 Rules"]
    D["Student / Virtual Patient
(Vue 3 + TypeScript)"] --> E["Spring Boot 3 API
RBAC · JWT · Case Sandbox"]
    E --> F["Graph Traversal & Weight Aggregation
Threshold Activation -> Top-3 Ranking"]
    C <--> F
    E <--> G["MySQL / H2 + Redis"]
    E <--> H["Optional LLM Dialogue
(Virtual Patient Role-Play)"]
```

### Key Features & Reasoning Pipeline

1. **Knowledge Graph Construction (`data/`, `src/`)**
   - Standardizes multi-source syndrome-element weight matrices (`Final_Matrix.csv`, `pattern_names.csv`) into symptom–element–pattern associations.
2. **Interpretable Graph Inference**
   - Given an observed symptom subset from four-diagnosis inquiry, traverses symptom-to-syndrome-element paths, accumulates rule weights, applies threshold activation, and outputs **Top-3 syndrome pattern recommendations** with traceable supporting paths.
3. **Training & Assessment Workstation (`zyzstp_ui/`)**
   - Full-stack simulation platform featuring virtual patient interaction, step-by-step syndrome differentiation scoring, and teaching analytics.

### Tech Stack

- **Backend**: Java 17, Spring Boot 3, MyBatis-Plus, Druid, Spring Security / JWT
- **Graph & Storage**: Neo4j (graph inference), MySQL 8 / H2 (`judge` demo profile), Redis
- **Frontend**: Vue 3, TypeScript, Vite

### Quick Start

1. **Backend (H2 Demo Mode — Zero External DB Setup)**
   ```bash
   export JWT_SECRET="replace-with-a-secret-at-least-32-characters"
   export DEEPSEEK_API_KEY="optional-api-key"
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=judge
   ```
   For MySQL + Neo4j mode, copy `.env.example`, set `DB_PASSWORD`, and run `seed_demo_data.sql` after schema initialization.

2. **Frontend**
   ```bash
   cd zyzstp_ui
   npm ci
   npm run dev
   ```

---

<a id="中文说明"></a>
## 中文说明

**望闻问智（TCM Diagnosis Knowledge Graph）** 是一套面向中医四诊教学、实训与考核的**知识图谱驱动辨证推理系统与实训工作站**。

### 核心技术亮点

- **知识图谱构建**：围绕 398 份电子病历与证候权重矩阵开展实体抽取、人工复核与术语标准化，构建包含 **632 个症状节点、53 个证素节点及 16,230 条关联规则** 的 Neo4j 知识图谱。
- **可解释辨证推理算法**：针对问诊采集的症状集合，通过 **图遍历 → 证素权重累加 → 阈值激活** 完成证型排序与 **Top-3 推荐**，支持可回溯路径解释。
- **全栈实训平台**：基于 Vue 3 + TypeScript + Spring Boot 3 + Neo4j + MySQL/H2 + Redis 构建，提供虚拟病人对话、辨证训练考核与教学分析看板。

### 目录结构

- `src/`：Spring Boot 3 后端源码、图谱推理引擎、JWT 鉴权与数据库初始化脚本
- `zyzstp_ui/`：Vue 3 + TypeScript 前端工程
- `data/`：症状-证素权重矩阵与拓扑特征数据
- `seed_demo_data.sql`：教学演示模拟案例脚本
- `deploy/`：Nginx 与部署参考模板
