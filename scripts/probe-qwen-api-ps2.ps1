param(
    [string]$BaseUrl = "http://172.16.40.103:8080/api/v1/",
    [string]$Model = "qwen-main"
)

$ErrorActionPreference = "Stop"

Add-Type -AssemblyName System.Web.Extensions
$serializer = New-Object System.Web.Script.Serialization.JavaScriptSerializer
$serializer.MaxJsonLength = 67108864
$serializer.RecursionLimit = 100

function Get-ApiKey {
    if ($env:QWEN_API_KEY -ne $null -and $env:QWEN_API_KEY.Trim().Length -gt 0) {
        return $env:QWEN_API_KEY
    }

    $secureKey = Read-Host "Enter the intranet Qwen API Key (input is hidden)" -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureKey)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}

function Save-Text {
    param(
        [string]$Path,
        [string]$Content
    )

    [IO.File]::WriteAllText($Path, $Content, (New-Object Text.UTF8Encoding($true)))
}

function Read-ResponseText {
    param($Response)

    if ($Response -eq $null) {
        return ""
    }

    $stream = $Response.GetResponseStream()
    if ($stream -eq $null) {
        return ""
    }

    $reader = New-Object IO.StreamReader($stream, [Text.Encoding]::UTF8)
    try {
        return $reader.ReadToEnd()
    }
    finally {
        $reader.Close()
        $stream.Close()
    }
}

function Get-ErrorJson {
    param($Exception)

    $details = @{
        type = $Exception.GetType().FullName
        message = $Exception.Message
    }

    if ($Exception.Response -ne $null) {
        try {
            $details.statusCode = [int]$Exception.Response.StatusCode
            $details.responseBody = Read-ResponseText $Exception.Response
        }
        catch {
            $details.responseReadError = $_.Exception.Message
        }
    }

    return $serializer.Serialize($details)
}

function Invoke-Probe {
    param(
        [string]$Name,
        [string]$Method,
        [string]$Uri,
        [string]$ApiKey,
        $Body,
        [string]$OutputPath
    )

    try {
        $request = [Net.HttpWebRequest]::Create($Uri)
        $request.Method = $Method
        $request.Accept = "application/json"
        $request.ContentType = "application/json; charset=utf-8"
        $request.Headers.Add("Authorization", "Bearer " + $ApiKey)
        $request.Timeout = 60000
        $request.ReadWriteTimeout = 60000
        $request.KeepAlive = $false

        if ($Method -eq "POST") {
            $jsonBody = $serializer.Serialize($Body)
            $bodyBytes = [Text.Encoding]::UTF8.GetBytes($jsonBody)
            $request.ContentLength = $bodyBytes.Length
            $requestStream = $request.GetRequestStream()
            try {
                $requestStream.Write($bodyBytes, 0, $bodyBytes.Length)
            }
            finally {
                $requestStream.Close()
            }
        }

        $response = $request.GetResponse()
        try {
            $responseText = Read-ResponseText $response
            Save-Text $OutputPath $responseText
        }
        finally {
            $response.Close()
        }

        return @{
            name = $Name
            success = $true
            output = $OutputPath
        }
    }
    catch {
        Save-Text $OutputPath (Get-ErrorJson $_.Exception)
        return @{
            name = $Name
            success = $false
            output = $OutputPath
        }
    }
}

$apiKey = Get-ApiKey
if ($apiKey -eq $null -or $apiKey.Trim().Length -eq 0) {
    throw "API Key cannot be empty"
}

$normalizedBaseUrl = $BaseUrl.TrimEnd('/')
$scriptDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$scriptDirectoryName = Split-Path -Leaf $scriptDirectory
if ($scriptDirectoryName -ieq "scripts") {
    $projectDirectory = Split-Path -Parent $scriptDirectory
}
else {
    $projectDirectory = $scriptDirectory
}

$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$outputDirectory = Join-Path $projectDirectory (".runtime\qwen-probe-" + $timestamp)
[IO.Directory]::CreateDirectory($outputDirectory) | Out-Null

$results = @()

$results += Invoke-Probe `
    -Name "models" `
    -Method "GET" `
    -Uri ($normalizedBaseUrl + "/models") `
    -ApiKey $apiKey `
    -Body $null `
    -OutputPath (Join-Path $outputDirectory "models.json")

$basicBody = @{
    model = $Model
    messages = @(
        @{ role = "system"; content = "You are an API connectivity test assistant." },
        @{ role = "user"; content = "Reply with exactly: CONNECTED" }
    )
    temperature = 0
    stream = $false
}
$results += Invoke-Probe `
    -Name "chat-basic" `
    -Method "POST" `
    -Uri ($normalizedBaseUrl + "/chat/completions") `
    -ApiKey $apiKey `
    -Body $basicBody `
    -OutputPath (Join-Path $outputDirectory "chat-basic.json")

$streamBody = @{
    model = $Model
    messages = @(
        @{ role = "system"; content = "You are an API streaming test assistant." },
        @{ role = "user"; content = "Reply with exactly: STREAM CONNECTED" }
    )
    temperature = 0
    stream = $true
}
$results += Invoke-Probe `
    -Name "chat-stream" `
    -Method "POST" `
    -Uri ($normalizedBaseUrl + "/chat/completions") `
    -ApiKey $apiKey `
    -Body $streamBody `
    -OutputPath (Join-Path $outputDirectory "chat-stream.txt")

$noThinkingBody = @{
    model = $Model
    messages = @(
        @{ role = "system"; content = "You are a query parser. Do not output reasoning." },
        @{ role = "user"; content = 'Reply only with JSON: {"status":"ok"}' }
    )
    temperature = 0
    stream = $false
    enable_thinking = $false
}
$results += Invoke-Probe `
    -Name "chat-no-thinking" `
    -Method "POST" `
    -Uri ($normalizedBaseUrl + "/chat/completions") `
    -ApiKey $apiKey `
    -Body $noThinkingBody `
    -OutputPath (Join-Path $outputDirectory "chat-no-thinking.json")

$toolsBody = @{
    model = $Model
    messages = @(
        @{
            role = "system"
            content = "You are a material query assistant. Always call search_materials for a material query."
        },
        @{ role = "user"; content = "Find materials whose brand number is T300." }
    )
    temperature = 0
    stream = $false
    tools = @(
        @{
            type = "function"
            function = @{
                name = "search_materials"
                description = "Search materials by validated conditions"
                parameters = @{
                    type = "object"
                    additionalProperties = $false
                    properties = @{
                        brandNumber = @{
                            type = "string"
                            description = "Material brand number"
                        }
                    }
                    required = @("brandNumber")
                }
            }
        }
    )
    tool_choice = "auto"
}
$results += Invoke-Probe `
    -Name "chat-tools" `
    -Method "POST" `
    -Uri ($normalizedBaseUrl + "/chat/completions") `
    -ApiKey $apiKey `
    -Body $toolsBody `
    -OutputPath (Join-Path $outputDirectory "chat-tools.json")

$summaryBuilder = New-Object Text.StringBuilder
[void]$summaryBuilder.Append("{")
[void]$summaryBuilder.Append('"testedAt":')
[void]$summaryBuilder.Append($serializer.Serialize((Get-Date).ToString("s")))
[void]$summaryBuilder.Append(',"baseUrl":')
[void]$summaryBuilder.Append($serializer.Serialize($normalizedBaseUrl))
[void]$summaryBuilder.Append(',"model":')
[void]$summaryBuilder.Append($serializer.Serialize($Model))
[void]$summaryBuilder.Append(',"apiKeyIncluded":false')
[void]$summaryBuilder.Append(',"powershellVersion":')
[void]$summaryBuilder.Append($serializer.Serialize($PSVersionTable.PSVersion.ToString()))
[void]$summaryBuilder.Append(',"results":[')

$resultIndex = 0
foreach ($result in $results) {
    if ($resultIndex -gt 0) {
        [void]$summaryBuilder.Append(',')
    }
    [void]$summaryBuilder.Append('{"name":')
    [void]$summaryBuilder.Append($serializer.Serialize([string]$result["name"]))
    [void]$summaryBuilder.Append(',"success":')
    if ([bool]$result["success"]) {
        [void]$summaryBuilder.Append('true')
    }
    else {
        [void]$summaryBuilder.Append('false')
    }
    [void]$summaryBuilder.Append(',"output":')
    [void]$summaryBuilder.Append($serializer.Serialize([string]$result["output"]))
    [void]$summaryBuilder.Append('}')
    $resultIndex++
}

[void]$summaryBuilder.Append(']}')
Save-Text (Join-Path $outputDirectory "summary.json") $summaryBuilder.ToString()

Write-Host ""
Write-Host "Probe completed. The API Key was not written to any output file." -ForegroundColor Green
Write-Host ("Output directory: " + $outputDirectory)
Write-Host "Send summary.json, models.json, chat-basic.json, chat-stream.txt, chat-no-thinking.json, and chat-tools.json to the developer."
