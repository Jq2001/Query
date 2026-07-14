# 物料信息查询台

这是一个基于 React、Spring Boot 2.7 和金蝶云星空 Java 1.8 SDK 的物料查询应用。

## 项目目录

```text
kingdee-query-console/
├─ front/       React 前端源码、依赖和构建产物
├─ back/        Spring Boot 后端、金蝶 SDK 和配置
├─ scripts/     Windows 启动脚本
├─ docs/        设计稿与开发说明
├─ runtime/     本地运行日志
└─ release/     内网部署交付包
```

除启动脚本外，开发命令应分别在 `front` 或 `back` 目录执行。

## 当前功能

- 只保留物料模块，金蝶表单对象为 `BD_MATERIAL`
- 输入物料编码或名称关键字时，通过金蝶 WebAPI 做模糊推荐
- 推荐接口只查询内部 ID、物料编码、物料名称，最多返回 10 条
- 点击“查询并填充”后，物料其他字段会直接填充到当前表格行
- 支持动态增加、删除查询行
- 单次最多查询 200 条物料编码

## 后端优化状态

### 1. 字段配置化

物料字段已经从 Java 代码迁移到：

```text
back/src/main/resources/application.yml
```

配置位置：

```yml
kingdee:
  modules:
    - key: materials
      label: 物料
      form-id: BD_MATERIAL
      id-field: FMATERIALID
      code-field: FNumber
      name-field: FName
      fields:
        - key: FNumber
          label: 编码
          type: text
```

以后如果公司金蝶字段发生变化，优先改这里的 `fields` 配置，不需要去 `ModuleRegistry.java` 里改 Java 代码。

正式部署时也可以通过外部 `application-prod.yml` 覆盖这段配置。

### 2. 金蝶调用日志化

后端调用金蝶 `executeBillQuery` 时会记录：

- `FormId`
- 字段数量
- 查询条件 `FilterString`
- 字段列表 `FieldKeys`
- 返回行数
- 调用耗时
- 失败原因

典型日志格式：

```text
kingdee_execute_success formId=BD_MATERIAL fieldCount=36 limit=3 rowCount=3 durationMs=680 filter="..." fieldKeys="..."
kingdee_execute_failed formId=BD_MATERIAL fieldCount=36 limit=3 durationMs=520 reason=...
```

注意：日志不会输出金蝶 AppSecret。

### 3. 错误提示业务化

后端现在会区分以下错误：

| 错误码 | 含义 |
| --- | --- |
| `KINGDEE_CONFIG_ERROR` | 金蝶 SDK 配置文件缺失、配置项缺失或格式错误 |
| `KINGDEE_AUTH_FAILED` | 金蝶鉴权失败，常见于 AppID、AppSecret、账套、用户名错误 |
| `KINGDEE_NETWORK_ERROR` | 金蝶服务连接失败、超时、内网地址或端口不通 |
| `KINGDEE_FIELD_ERROR` | 字段标识不存在、字段未发布，或集成用户没有字段权限 |
| `KINGDEE_QUERY_FAILED` | 其他金蝶查询失败 |
| `BAD_REQUEST` | 前端请求参数不合法 |

前端仍然读取返回 JSON 里的 `message` 显示给用户，兼容原来的处理方式。

## SDK 放置方式

当前项目把金蝶 Java 1.8 SDK 放在后端项目内：

```text
back/libs/k3cloud-webapi-sdk-java1.8-v8.2.0.jar
```

`back/pom.xml` 通过相对路径引用这个 jar。Maven 构建时可能提示 `systemPath` warning，这是本地 jar 引用的正常警告，当前项目可以正常编译和打包。

正式团队环境更推荐把 SDK 上传到公司 Maven 私服。

## 金蝶连接配置

默认读取：

```text
back/config/kdwebapi.properties
```

配置模板：

```powershell
Copy-Item back\config\kdwebapi.example.properties back\config\kdwebapi.properties
```

正式环境建议把真实配置放到安全目录，并通过环境变量指定：

```powershell
$env:KINGDEE_CONFIG_FILE='D:\secure\kdwebapi.properties'
```

或启动时指定：

```powershell
java -jar kingdee-query-api-0.1.0.jar --kingdee.config-file=D:\secure\kdwebapi.properties
```

## 开发运行

### 本地模拟模式

如果只是想在自己电脑上体验页面流程，不想连接金蝶，可以使用模拟模式。

模拟模式特点：

- 不读取 `kdwebapi.properties`
- 不访问金蝶 WebAPI
- 后端返回内置测试物料数据
- 可以体验下拉推荐、选择物料、查询并填充、增加/删除行

先启动后端模拟模式：

```powershell
cd back
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mock
```

再打开一个终端并启动前端：

```powershell
cd front
pnpm dev
```

访问：

```text
http://127.0.0.1:5173
```

也可以直接运行脚本：

```text
scripts/start-mock-backend.bat
scripts/start-frontend.bat
```

连接真实金蝶时使用：

```text
scripts/start-real-backend.bat
scripts/start-frontend.bat
```

可以尝试输入这些关键字：

```text
100101
LTP220
碳纤维
预浸料
E40
```

可以精确查询这些模拟物料编码：

```text
100101010100001
100101010100002
100101010100003
100101010100004
100101010100005
100101010100006
100101010100007
100101010100008
```

### 真实金蝶模式

后端：

```powershell
cd back
.\mvnw.cmd spring-boot:run
```

前端：

```powershell
cd front
pnpm install
pnpm dev
```

访问：

```text
http://127.0.0.1:5173
```

## 打包

后端：

```powershell
cd back
.\mvnw.cmd package
```

生成：

```text
back/target/kingdee-query-api-0.1.0.jar
```

前端：

```powershell
cd front
pnpm build
```

生成：

```text
front/dist/
```

## 后端查询保护

真实金蝶模式现在统一通过 `KingdeeGateway` 调用 SDK，默认配置为：

```yml
kingdee:
  client:
    connect-timeout-seconds: 5
    request-timeout-seconds: 15
    stock-timeout-seconds: 15
    max-concurrent-requests: 8
    acquire-timeout-millis: 500
  circuit-breaker:
    failure-rate-threshold: 50
    sliding-window-size: 10
    minimum-number-of-calls: 5
    open-state-seconds: 20
  cache:
    suggestion-ttl-seconds: 20
    # 0 表示关闭详情缓存，保证实时读取金蝶
    record-ttl-seconds: 0
```

- 物料编码在后端统一去空、去重，单次最多接受 200 个输入。
- 推荐结果短暂缓存；物料详情默认不缓存，每次读取金蝶当前数据。若以后允许短暂延迟，可把 `record-ttl-seconds` 改为正数。
- 金蝶并发达到上限后快速返回 `KINGDEE_BUSY`，不会无限堆积线程。
- `/api/health` 的金蝶鉴权结果默认缓存 30 秒。

### 字段校验与按需自愈

字段校验不会在程序启动时执行。管理员可以在真实金蝶环境部署或修改字段配置后主动调用：

```text
POST /api/admin/modules/materials/field-validation
```

查看当前结果：

```text
GET /api/admin/modules/materials/field-validation
```

校验先尝试一次查询全部字段；失败后只针对字段错误进行二分拆分定位。网络、鉴权等错误会立即停止，不会被误判成字段错误。若管理员尚未主动校验，明细查询第一次遇到“字段不存在”时也会自动触发同一套校验，去掉无效字段并重试当前查询。并发请求只允许一个校验过程执行。

结果保存到：

```text
config/field-capabilities.json
```

后续查询只使用校验通过的字段，不会每次重复探测。字段配置发生变化时，原校验结果因指纹不一致会自动失效；管理员可以重新校验，也可以由下一次字段错误触发按需校验。
