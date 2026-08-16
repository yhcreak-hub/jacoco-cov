# jacoco-cov

> 基于 JaCoCo + Git 二次开发的**一站式 Java 代码覆盖率收集与精准测试平台**

本项目源自 Super-Jacoco，在覆盖率收集能力之上，扩展了**精准测试**相关能力：通过接口自动化/手工执行统计 API 与后端方法的对应关系，为"代码变更 → 精准回归用例筛选"提供数据基础。

---

## 目录

- [产品特性](#产品特性)
- [精准测试能力](#精准测试能力)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [快速开始](#快速开始)
- [接口文档](#接口文档)
- [覆盖率收集原理](#覆盖率收集原理)
- [常见问题](#常见问题)

---

## 产品特性

| 特性 | 说明 |
|------|------|
| **通用** | 既支持单元测试覆盖率收集，也支持手工测试覆盖率收集；既支持全量覆盖率收集，也支持 diff（增量）覆盖率收集 |
| **无侵入** | 采用 JaCoCo on-the-fly 模式，无需对开发代码做任何改造，即可收集覆盖率数据 |
| **精准测试** | 统计 API ↔ 后端方法映射关系，支撑"代码变更 → 精准回归"落地 |
| **高可用** | 分布式架构，任务机可无限扩展，避免任务机 down 机或任务过多时出现性能瓶颈 |
| **可视化** | 提供 HTML 格式的覆盖率报告，可读性高 |
| **接口监控** | 内置 ko-time 接口耗时监控，可观测接口性能 |

---

## 精准测试能力

> 本项目区别于 Super-Jacoco 的核心扩展：**建立"接口(API) ↔ 后端方法(Method)"的对应关系**，这是精准回归测试的数据基础。

### 核心流程

```
接口自动化用例 / 手工测试执行
        │
        ▼
通过 JaCoCo 收集执行期间命中的后端方法
        │
        ▼
统计 API 路径 ↔ 命中的方法集合 → 落库（CovMethod 表）
        │
        ▼
按应用 + uuid 查询"已覆盖 / 未覆盖"的 API
        │
        ▼
代码变更时 → 对比变更方法 → 筛选需回归的用例
```

### 相关模块

| 模块 | 说明 |
|------|------|
| `ExactTestController` | 精准测试接口（`/exact/*`），带 token 鉴权 |
| `CovMethodDao` / `CovMethodEntity` | API ↔ 方法映射的持久化 |
| `XmlUtils` | 方法解析能力增强 |
| `ko-time` | 接口耗时监控（AOP 实现） |

---

## 技术栈

- **基础框架**：Spring Boot / MyBatis / Lombok
- **覆盖率引擎**：JaCoCo core + agent + CLI
- **数据库**：MySQL
- **精准测试**：API ↔ 方法映射（CovMethod）、ko-time 接口监控
- **辅助库**：dom4j（XML 解析）、jodd-core、commons-lang、jackson-mapper-asl
- **环境要求**：JDK 1.8+ / Maven 3+ / Git

---

## 项目结构

```
jacoco-cov
├── pom.xml                          # Maven 构建配置
├── sql/                             # 数据库建表脚本
├── jacoco/                          # JaCoCo agent / CLI jar
└── src/main/
    ├── resources/
    │   ├── application.properties   # 数据源 / GitLab / token 配置
    │   ├── mapper/*.xml             # MyBatis Mapper
    │   └── logback.xml
    └── java/com/xiaoju/basetech/
        ├── CodeCovApplication.java  # 启动入口
        ├── controller/
        │   ├── CodeCovController.java   # 覆盖率收集接口（/cov/*）
        │   └── ExactTestController.java # 精准测试接口（/exact/*）
        ├── service/                 # 业务层（覆盖率任务、精准测试）
        ├── dao/                     # 数据访问层
        ├── entity/                  # 实体与请求 / 响应对象
        ├── config/                  # Swagger / 全局异常 / 调度配置
        ├── job/                     # 定时任务
        └── util/                    # 工具类（Git、编译、报告解析等）
```

---

## 快速开始

### 1. 环境准备

- JDK 1.8+、Maven 3+
- MySQL（存储覆盖率任务与精准测试映射数据）
- Git（服务端需能访问目标代码仓库）

### 2. 数据库初始化

创建数据库后，执行 `sql/` 目录下的建表 SQL。

### 3. 修改配置

编辑 `src/main/resources/application.properties`：

```properties
# 数据源
spring.datasource.url=jdbc:mysql://IP:端口/数据库名?useUnicode=true&characterEncoding=utf8
spring.datasource.username=your_username
spring.datasource.password=your_password

# GitLab 账号（用于拉取代码）
gitlab.username=your_gitlab_username
gitlab.password=your_gitlab_password

# 精准测试接口鉴权 token（/exact/* 接口请求头校验）
jacoco.token=your_token
```

> 注：本项目使用 `application.properties` 中的 `spring.profiles.active` 切换环境（dev / pro）。

### 4. 编译打包

```bash
mvn package -Dmaven.test.skip=true
```

### 5. 启动服务

```bash
nohup java -jar target/jacoco-cov-*.jar > /dev/null 2>&1 &
```

默认端口 **8899**。

---

## 接口文档

所有接口统一返回 `HttpResult<T>` 包装结构：`{"code": 200, "data": ..., "msg": "..."}`。

### 覆盖率收集接口（/cov/*）

#### 1. 触发单元测试覆盖率收集

- **URL**：`POST /cov/triggerUnitCover`
- **请求体**：

```json
{
  "uuid": "uuid",
  "type": 1,
  "gitUrl": "git@git",
  "subModule": "",
  "baseVersion": "master",
  "nowVersion": "feature",
  "envType": "-Ptest"
}
```

- **返回**：`{"code":200,"data":true,"msg":"msg"}`

#### 2. 查询单元测试覆盖率结果

- **URL**：`GET /cov/getUnitCoverResult?uuid=xxx`
- **返回**：

```json
{
  "code": 200,
  "data": {
    "coverStatus": 1,
    "errMsg": "msg",
    "lineCoverage": 100.0,
    "branchCoverage": 100.0,
    "logFile": "file content",
    "reportUrl": "http://"
  },
  "msg": "msg"
}
```

> `coverStatus`：-1 失败 / 1 成功 / 0 进行中

#### 3. 触发环境覆盖率收集

- **URL**：`POST /cov/triggerEnvCov`
- **请求体**：

```json
{
  "uuid": "uuid",
  "type": 1,
  "gitUrl": "git@git",
  "subModule": "",
  "baseVersion": "master",
  "nowVersion": "feature",
  "address": "127.0.0.1",
  "port": "8088"
}
```

- **备注**：`address` / `port` 为被测模块部署服务器的 IP 和端口。需提前将 `jacoco/org.jacoco.agent-0.8.5-runtime.jar` 拷贝到服务器，被测服务启动时添加 JVM 参数：

```bash
-javaagent:/home/xxx/org.jacoco.agent-0.8.5-runtime.jar=includes=*,output=tcpserver,address=*,port=18513
```

#### 4. 查询环境覆盖率结果

- **URL**：`GET /cov/getEnvCoverResult?uuid=xxx`
- **返回**：同接口 2 的结构

#### 5. 本机模式获取环境覆盖率

- **URL**：`POST /cov/getLocalCoverResult`
- **功能**：被测代码部署与覆盖率服务同机时，直接读取本机源码和 class 文件

#### 6. 按时间获取代码提交

- **URL**：`POST /cov/getCodeCommitsByTime`

#### 7. 按分支获取代码提交

- **URL**：`POST /cov/getCodeCommitsByBranch`

#### 8. 收集 Git 提交信息

- **URL**：`POST /cov/collectGitCommitsInfo`

#### 9. 按 ref 获取代码提交

- **URL**：`GET /cov/getCodeCommitsByRef`

### 精准测试接口（/exact/*）

> 以下接口需要请求头携带 `token`，与服务端 `jacoco.token` 配置一致（小写比较）。

#### 10. 获取 API 与方法映射（实时统计）

- **URL**：`POST /exact/getApiMapList2`
- **功能**：通过接口自动化或手动执行，实时统计 API 与后端方法的对应关系
- **请求头**：`token: xxx`

#### 11. 获取 API 与方法映射（DB 查询）

- **URL**：`POST /exact/getApiMapList`
- **功能**：从数据库查询已落库的 API ↔ 方法映射关系
- **请求头**：`token: xxx`

---

## 覆盖率收集原理

### 单元测试覆盖率

1. 通过 Git 克隆目标仓库到任务机；
2. 编译被测代码，利用 Maven 执行测试用例；
3. 测试执行期间通过 JaCoCo on-the-fly 模式实时收集覆盖率；
4. 结合 diff 方法集计算，生成**增量 / 全量**覆盖率报告。

### 环境（手工测试）覆盖率

1. 被测服务以 JaCoCo agent TCP Server 模式启动（`output=tcpserver`），收集期间无需重启；
2. 手工测试执行完毕后，覆盖率服务通过 TCP 从被测服务 dump `jacoco.exec` 数据；
3. 多次 dump 的数据合并后，结合代码克隆、编译与 diff 分析，生成 HTML 覆盖率报告。

### 精准测试映射

1. 接口自动化 / 手工测试执行时，JaCoCo 记录命中的后端方法；
2. 按 API 路径聚合方法集合，落库 `CovMethod` 表；
3. 按应用 + uuid 查询"已覆盖 / 未覆盖"API，支撑精准回归。

---

## 常见问题

| 问题 | 排查建议 |
|------|---------|
| 任务一直处于"进行中" | 查看任务日志；确认 Git 仓库可访问、编译耗时是否过长 |
| 环境覆盖率收集不到数据 | 确认被测服务已添加 `-javaagent` 参数、TCP 端口可连通、`address`/`port` 配置正确 |
| `/exact/*` 接口返回无权限 | 确认请求头 `token` 与服务端 `jacoco.token` 配置一致 |
| 报告无法访问 | 确认报告生成目录与静态资源映射配置正确 |

---

## License

本项目为内部质量平台项目，基于开源 Super-Jacoco 扩展，请遵守相关开源协议与公司规范。
