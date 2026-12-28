$ErrorActionPreference = "Stop"

# Input credentials
$secret = Read-Host "Enter Telegram Bot Token" -AsSecureString

$botToken = [System.Net.NetworkCredential]::new(
    "",
    $secret
).Password.Trim()

if ($botToken -notmatch '^[0-9]+:[A-Za-z0-9_-]{20,}$') {
    throw "Invalid Telegram Bot Token format"
}

$telegramId = [long](Read-Host "Enter your Telegram ID")

if ($telegramId -le 0) {
    throw "Invalid Telegram ID"
}

# Generate timestamp
$authDate = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

# Create test Telegram user
$userJson = @{
    id = $telegramId
    first_name = "Alexandros"
    username = "test_user"
} | ConvertTo-Json -Compress

# Create data check string
$dataCheck = "auth_date=$authDate`nuser=$userJson"

# Initialize HMAC SHA256
$hmac = New-Object System.Security.Cryptography.HMACSHA256

try {

    # Generate secret key
    $hmac.Key = [Text.Encoding]::UTF8.GetBytes("WebAppData")

    $secretKey = $hmac.ComputeHash(
        [Text.Encoding]::UTF8.GetBytes($botToken)
    )

    # Generate signature
    $hmac.Key = $secretKey

    $dataBytes = [Text.Encoding]::UTF8.GetBytes($dataCheck)

    $hashBytes = $hmac.ComputeHash($dataBytes)

    $hash = [BitConverter]::ToString($hashBytes)

    $hash = $hash.Replace("-", "").ToLowerInvariant()

    # Encode Telegram user data
    $encodedUser = [Uri]::EscapeDataString($userJson)

    # Generate initData
    $initData = "auth_date=$authDate&user=$encodedUser&hash=$hash"

    # Build request JSON
    $json = @{
        initData = $initData
    } | ConvertTo-Json

    # Copy JSON to clipboard
    $json | Set-Clipboard

    Write-Host ""
    Write-Host "InitData generated successfully!" -ForegroundColor Green
    Write-Host "JSON copied to clipboard." -ForegroundColor Green
    Write-Host "Validity period: 5 minutes." -ForegroundColor Yellow

} finally {

    $hmac.Dispose()
    Remove-Variable botToken, secret, secretKey -ErrorAction SilentlyContinue
}