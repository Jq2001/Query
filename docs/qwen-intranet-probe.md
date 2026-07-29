# 内网 Qwen 接口检测

该检测用于确认公司内网 Qwen 服务是否兼容 OpenAI 风格的模型列表、聊天补全、流式输出、关闭思考模式和工具调用协议。

脚本不会把 API Key 写入输出文件，也不会查询任何公司业务数据。测试内容只有固定的“连接成功”和“T300”示例。

## 运行方式

在能够访问 `172.16.40.103:8080` 的内网 Windows 电脑上打开 PowerShell，进入项目目录后执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\probe-qwen-api.ps1
```

如果内网电脑的 PowerShell 版本为 2.0，请改用兼容脚本：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\probe-qwen-api-ps2.ps1
```

脚本会提示输入 API Key，输入过程中屏幕不会显示字符。不要把 API Key 写入脚本、截图、聊天消息或 Git 仓库。

如果实际地址或模型名发生变化，可以显式传入：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\probe-qwen-api.ps1 `
  -BaseUrl "http://172.16.40.103:8080/api/v1/" `
  -Model "qwen-main"
```

## 输出结果

结果保存在项目根目录下的：

```text
.runtime\qwen-probe-时间戳\
```

请将以下文件发回，文件中不包含 API Key：

```text
summary.json
models.json
chat-basic.json
chat-stream.txt
chat-no-thinking.json
chat-tools.json
```

如果某项检测失败，也请发送对应 JSON；其中会保留 HTTP 状态码和接口错误消息，便于确认真实协议。
