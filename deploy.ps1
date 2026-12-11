param(
    [switch]$NoBrowser
)

$ErrorActionPreference = "Stop"

$projectPath = $PSScriptRoot
$javaHome = $env:JAVA_HOME
if ((-not $javaHome -or -not (Test-Path -LiteralPath (Join-Path $javaHome "bin\javac.exe"))) -and
        (Test-Path -LiteralPath "C:\Dev\jdk8u504-b01\bin\javac.exe")) {
    $javaHome = "C:\Dev\jdk8u504-b01"
}
if (-not $javaHome -or -not (Test-Path -LiteralPath (Join-Path $javaHome "bin\javac.exe"))) {
    $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($javaCommand) { $javaHome = Split-Path (Split-Path $javaCommand.Source -Parent) -Parent }
}
$tomcatHome = $env:CATALINA_HOME
if ((-not $tomcatHome -or -not (Test-Path -LiteralPath (Join-Path $tomcatHome "bin\startup.bat"))) -and
        (Test-Path -LiteralPath "C:\Dev\apache-tomcat-9.0.122\bin\startup.bat")) {
    $tomcatHome = "C:\Dev\apache-tomcat-9.0.122"
}
if (-not $javaHome -or -not (Test-Path -LiteralPath (Join-Path $javaHome "bin\javac.exe"))) {
    throw "JDK 8 introuvable. Configurez JAVA_HOME vers le dossier du JDK."
}
if (-not $tomcatHome -or -not (Test-Path -LiteralPath (Join-Path $tomcatHome "bin\startup.bat"))) {
    throw "Tomcat 9 introuvable. Configurez CATALINA_HOME vers le dossier de Tomcat."
}
$demoPath = Join-Path $projectPath "demo-app"
$warPath = Join-Path $demoPath "target\eddy-demo.war"
$deployPath = Join-Path $tomcatHome "webapps\eddy-demo.war"
$sourcePatientView = Join-Path $demoPath "src\main\webapp\WEB-INF\views\patient.jsp"
$deployedViews = Join-Path $tomcatHome "webapps\eddy-demo\WEB-INF\views"
$deployedPatientView = Join-Path $deployedViews "patient.jsp"
$tomcatStartup = Join-Path $tomcatHome "bin\startup.bat"
$applicationUrl = "http://localhost:8080/eddy-demo/"
$healthCheckUrl = $applicationUrl

function Test-TcpPort {
    param(
        [string]$ComputerName,
        [int]$Port
    )

    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $connection = $client.BeginConnect($ComputerName, $Port, $null, $null)
        if (-not $connection.AsyncWaitHandle.WaitOne(1000)) {
            return $false
        }
        $client.EndConnect($connection)
        return $true
    }
    catch {
        return $false
    }
    finally {
        $client.Close()
    }
}

function Test-ApplicationReady {
    try {
        $response = Invoke-WebRequest -UseBasicParsing -Uri $healthCheckUrl -TimeoutSec 3
        return ($response.StatusCode -eq 200 -and $response.Content -match '<form[^>]+method="post"')
    }
    catch {
        return $false
    }
}

if (-not (Get-Command mvn.cmd -ErrorAction SilentlyContinue)) {
    throw "Maven est introuvable. Installez Maven et ajoutez mvn.cmd au PATH."
}

$env:JAVA_HOME = $javaHome
$env:CATALINA_HOME = $tomcatHome
$env:Path = (Join-Path $javaHome "bin") + ";" + $env:Path

Push-Location $projectPath
try {
    Write-Host "[1/5] Building and installing Eddy Framework..." -ForegroundColor Cyan
    mvn.cmd clean install
    if ($LASTEXITCODE -ne 0) {
        throw "Framework build failed."
    }

    Write-Host "[2/5] Building the demo application..." -ForegroundColor Cyan
    Push-Location $demoPath
    try {
        mvn.cmd clean package
        if ($LASTEXITCODE -ne 0) {
            throw "Demo application build failed."
        }
    }
    finally {
        Pop-Location
    }

    Write-Host "[3/5] Deploying eddy-demo.war to Tomcat..." -ForegroundColor Cyan
    Copy-Item -LiteralPath $warPath -Destination $deployPath -Force

    Write-Host "[4/5] Starting Tomcat when necessary..." -ForegroundColor Cyan
    if (-not (Test-TcpPort -ComputerName "127.0.0.1" -Port 8080)) {
        Start-Process `
            -FilePath $tomcatStartup `
            -WorkingDirectory (Join-Path $tomcatHome "bin") `
            -WindowStyle Hidden
    }
    else {
        Write-Host "Tomcat is already listening on port 8080."
    }

    Write-Host "[5/5] Waiting for the application..." -ForegroundColor Cyan
    $deadline = (Get-Date).AddSeconds(90)
    while (-not (Test-ApplicationReady) -or
            -not (Test-Path -LiteralPath $deployedPatientView) -or
            (Get-FileHash -LiteralPath $deployedPatientView).Hash -ne (Get-FileHash -LiteralPath $sourcePatientView).Hash) {
        if ((Get-Date) -ge $deadline) {
            throw "The application did not start within 90 seconds. Check $tomcatHome\logs"
        }
        Start-Sleep -Seconds 1
    }

    # WAR entries can keep an old timestamp, leaving Jasper's cached JSP in use.
    Get-ChildItem -LiteralPath $deployedViews -Filter "*.jsp" -File -Recurse |
        ForEach-Object { $_.LastWriteTime = Get-Date }

    Write-Host "Application ready: $applicationUrl" -ForegroundColor Green
    if (-not $NoBrowser) {
        Start-Process -FilePath $applicationUrl
    }
}
catch {
    Write-Host "Deployment failed: $($_.Exception.Message)" -ForegroundColor Red
    throw
}
finally {
    Pop-Location
}
