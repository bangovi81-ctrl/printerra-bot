[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)]
    [ValidateSet('Validate','Build','Deploy','Check','Tunnel','Menu')]
    [string]$Phase,

    [Parameter(Mandatory=$true)]
    [string]$ConfigDir,

    [string]$PublicUrl
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$VerbosePreference = 'SilentlyContinue'

# The script runs from the Jenkins SCM workspace. Secrets are taken from a
# separately managed local folder; never copy them into that workspace.
$repo = Split-Path -Parent $PSScriptRoot
$localConfig = (Resolve-Path -LiteralPath $ConfigDir).Path
$envFile = Join-Path $localConfig '.env.microservices'
$keys = Join-Path $localConfig 'printerra-authorization/secrets'
$privateKey = Join-Path $keys 'authorization-private.pem'
$publicKey = Join-Path $keys 'authorization-public.pem'
foreach ($file in @($envFile,$privateKey,$publicKey)) {
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) {
        throw "Missing required configuration file: $file"
    }
    if ((Get-Item -LiteralPath $file).Length -eq 0) {
        throw "Configuration file is empty: $file"
    }
}
$env:PRINTERRA_KEYS_DIR = ((Resolve-Path -LiteralPath $keys).Path -replace '\\','/')
$env:MINIAPP_TEST_LOGIN = 'false'

$composeArgs = @(
    'compose',
    '--project-name','printerra-platform',
    '--project-directory',$repo,
    '--env-file',$envFile,
    '-f',(Join-Path $repo 'compose.microservices.yml'),
    '-f',(Join-Path $repo 'compose.miniapp.yml'),
    '-f',(Join-Path $repo 'compose.jenkins.yml')
)
$applicationServices = @('registration','authorization','orders','notifications','miniapp')
$requiredServices = $applicationServices + @('registration-db','orders-db','notifications-db')

function Invoke-Compose {
    param([string[]]$Arguments)
    & docker @composeArgs @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Docker Compose failed (exit $LASTEXITCODE)."
    }
}

# Captures logs (including cloudflared's stderr) without printing their contents.
function Get-TunnelLogs {
    $savedPreference = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $lines = & docker @composeArgs logs --no-color --no-log-prefix tunnel 2>&1
        if ($LASTEXITCODE -ne 0) { return '' }
        return (($lines | ForEach-Object { $_.ToString() }) -join "`n")
    } finally {
        $ErrorActionPreference = $savedPreference
    }
}

function Get-HttpStatus {
    param([string]$Url)

    $status = & curl.exe `
        --silent `
        --output NUL `
        --write-out '%{http_code}' `
        --max-time 15 `
        $Url

    if ($LASTEXITCODE -ne 0) {
        Write-Host "Connection failed: $Url"
        return 0
    }

    if ($status -notmatch '^\d{3}$') {
        return 0
    }

    Write-Host "HTTP $status - $Url"

    return [int]$status
}

function Test-Frontend {
    param([string]$BaseUrl)

    $previousPreference = $ErrorActionPreference

    try {
        $ErrorActionPreference = 'Continue'

        $response = @(
            & curl.exe `
                --silent `
                --show-error `
                --connect-timeout 10 `
                --max-time 20 `
                --write-out '\n%{http_code}' `
                "$BaseUrl/" 2>&1
        )

        $exitCode = $LASTEXITCODE

    } finally {
        $ErrorActionPreference = $previousPreference
    }

    if ($exitCode -ne 0) {
        Write-Host "Frontend connection failed: $BaseUrl"
        Write-Host "CURL EXIT CODE: $exitCode"

        $response | ForEach-Object {
            Write-Host $_.ToString()
        }

        return $false
    }

    if ($response.Count -lt 2) {
        Write-Host "Empty or incomplete HTTP response"
        return $false
    }

    $status = $response[-1]
    $content = $response -join "`n"

    $validTitle = $content -match '<title>\s*Printerra'

    Write-Host "URL: $BaseUrl"
    Write-Host "HTTP STATUS: $status"
    Write-Host "VALID TITLE: $validTitle"

    return ($status -eq '200' -and $validTitle)
}

function Test-Api {
    param([string]$BaseUrl)

    return (
        (Get-HttpStatus ($BaseUrl + '/api/v1/auth/me')) -eq 401 -and
        (Get-HttpStatus ($BaseUrl + '/api/v1/orders?status=ALL&page=0')) -eq 401
    )
}

switch ($Phase) {
    'Validate' {
        if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
            throw 'Docker CLI not found in the Windows Jenkins agent PATH.'
        }
        $os = (& docker info --format '{{.OSType}}' | Out-String).Trim()
        if ($LASTEXITCODE -ne 0 -or $os -ne 'linux') {
            throw 'Jenkins must be able to access Docker Desktop in Linux-container mode.'
        }
        # No rendered Compose secrets printed.
        Invoke-Compose @('config','--quiet')
        Write-Host 'Docker and Compose configuration are valid.'
    }
    'Build' {
        Invoke-Compose (@('build') + $applicationServices)
    }
    'Deploy' {
        # Keep prior DB and files volumes. Do not down, prune, or delete data.
        Invoke-Compose (@('up','-d','--no-build') + $applicationServices)
    }
    'Check' {
        $ready = $false
        for ($i=0; $i -lt 30; $i++) {
            $running = @(Invoke-Compose @('ps','--status','running','--services'))
            $missing = @($requiredServices | Where-Object { $_ -notin $running })
            if ($missing.Count -eq 0 -and
                (Test-Frontend 'http://127.0.0.1:8085') -and
                (Test-Api 'http://127.0.0.1:8085')) {
                $ready = $true
                break
            }
            Start-Sleep -Seconds 4
        }
        if (-not $ready) {
            Invoke-Compose @('ps','-a')
            throw 'Services failed the local smoke check.'
        }
        Invoke-Compose @('ps')
        Write-Host 'Frontend reachable; protected API endpoints return 401 as expected.'
    }
    'Tunnel' {
        # Container remains active after Jenkins finishes. Never reuse a stale URL.
        $urlFile = Join-Path $repo 'miniapp-url.txt'
        if (Test-Path -LiteralPath $urlFile) { Remove-Item -LiteralPath $urlFile -Force }
        Invoke-Compose @('up','-d','--no-build','--no-deps','tunnel')
        $url = ''
        for ($i=0; $i -lt 30; $i++) {
            $log = Get-TunnelLogs
            $matches = [regex]::Matches($log,'https://[a-z0-9-]+\.trycloudflare\.com')
            if ($matches.Count -gt 0) {
                $candidate = $matches[$matches.Count-1].Value
                if ((Test-Frontend $candidate) -and (Test-Api $candidate)) {
                    $url = $candidate
                    break
                }
            }
            Start-Sleep -Seconds 4
        }
        if (-not $url) {
            throw 'Quick Tunnel URL could not be verified. Check tunnel logs.'
        }
        Set-Content -LiteralPath $urlFile -Value $url -Encoding ASCII
        Write-Host "Verified Mini App endpoint: $url"
    }
    'Menu' {
        if ($PublicUrl -notmatch '^https://[a-z0-9-]+\.trycloudflare\.com$') {
            throw 'Unexpected Mini App tunnel URL. Telegram menu not changed.'
        }
        if (-not (Test-Frontend $PublicUrl) -or -not (Test-Api $PublicUrl)) {
            throw 'Public endpoint not ready. Telegram menu not changed.'
        }
        # Retrieve the existing bot token from the deployed auth container.
        # Store it only in memory; do not print it or pass it as a process argument.
        $botToken = ((Invoke-Compose @('exec','-T','authorization','printenv','TELEGRAM_BOT_TOKEN')) -join '').Trim()
        if ($botToken -notmatch '^[0-9]+:[A-Za-z0-9_-]{20,}$') {
            throw 'Invalid bot token in deployed Authorization container.'
        }
        try {
            $body = @{
                menu_button = @{
                    type = 'web_app'
                    # Unicode escapes represented by character codes so the PS 5.1
                    # script is portable even when loaded without a UTF-8 BOM.
                    text = -join ([char[]]@(1047,1072,1082,1072,1079,1099))
                    web_app = @{ url = $PublicUrl }
                }
            } | ConvertTo-Json -Depth 5 -Compress
            try {
                $result = Invoke-RestMethod -Uri ("https://api.telegram.org/bot"+$botToken+"/setChatMenuButton") `
                    -Method Post -ContentType 'application/json; charset=utf-8' -Body ([Text.Encoding]::UTF8.GetBytes($body)) -TimeoutSec 20
            } catch {
                # Avoid printing exception URLs, which might include the bot token.
                throw 'Telegram rejected the menu update or is unreachable. Bot token was not logged.'
            }
            if ($result.ok -ne $true -or $result.result -ne $true) {
                throw 'Telegram did not confirm the menu button update.'
            }
            Write-Host "Telegram default menu button updated: $PublicUrl"
        } finally {
            Remove-Variable botToken -ErrorAction SilentlyContinue
        }
    }
}
