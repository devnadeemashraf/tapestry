<#
Creates the key that signs Tapestry and stores it as GitHub Actions secrets.
Every future update must be signed with this same key, so back up the folder it makes.
If it stops halfway, run it again: it keeps the key it made and finishes the upload.

Run this from the project folder, or give the full path to this file:

    powershell -ExecutionPolicy Bypass -File scripts\new-signing-key.ps1 -Name "Your Name"
#>
param(
    [Parameter(Mandatory)] [string] $Name,
    [string] $Repo = "devnadeemashraf/tapestry",
    [string] $Folder = (Join-Path $HOME "tapestry-signing"),
    [string] $JavaHome = $(if ($env:JAVA_HOME) { $env:JAVA_HOME } else { "C:\Android\jdk-21" })
)
$ErrorActionPreference = "Stop"

$keytool = Join-Path $JavaHome "bin\keytool.exe"
if (-not (Test-Path $keytool)) { throw "keytool not found at $keytool. Pass -JavaHome with your JDK folder." }
if ($Name -notmatch '^[\p{L}\p{M} .''-]+$') { throw "Use only letters, spaces, dots, hyphens and apostrophes in the name." }
$store = Join-Path $Folder "tapestry.jks"
$details = Join-Path $Folder "keystore.properties"
gh repo view $Repo --json name | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Can't open $Repo with the GitHub CLI. Create the repo or run 'gh auth login' first." }

function Save-Secret([string] $Key, [string] $Value) {
    # GitHub sometimes answers with a server error, so give it a few chances.
    foreach ($wait in 2, 5, 10, 0) {
        gh secret set $Key --repo $Repo --body $Value
        if ($LASTEXITCODE -eq 0) { return }
        if ($wait) { Write-Host "GitHub did not accept $Key. Trying again in $wait seconds."; Start-Sleep $wait }
    }
    throw "Could not save $Key to GitHub. Your key is safe in $Folder. Run this script again later to finish."
}

# keytool and gh report progress on stderr, which PowerShell would otherwise treat as a failure.
$ErrorActionPreference = "Continue"
try {
    if (Test-Path $store) {
        if (-not (Test-Path $details)) { throw "Found $store but not its password in $details. Restore that file from your backup." }
        $line = Get-Content $details | Where-Object { $_ -like "storePassword=*" } | Select-Object -First 1
        $env:TAPESTRY_NEW_PASSWORD = "$line".Substring("storePassword=".Length)
        Write-Host "Using the key you already have in $Folder."
    }
    else {
        New-Item -ItemType Directory -Force $Folder | Out-Null
        $letters = [char[]]"ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        $bytes = New-Object byte[] 40
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        $env:TAPESTRY_NEW_PASSWORD = -join ($bytes | ForEach-Object { $letters[$_ % $letters.Length] })

        # The password goes to disk first, so there is never a key without one.
        @(
            "storeFile=$($store -replace '\\', '/')"
            "storePassword=$env:TAPESTRY_NEW_PASSWORD"
            "keyAlias=tapestry"
            "keyPassword=$env:TAPESTRY_NEW_PASSWORD"
        ) | Set-Content -Encoding ascii $details
        & $keytool -genkeypair -keystore $store -storetype PKCS12 -alias tapestry -keyalg RSA -keysize 4096 -validity 10950 `
            -dname "CN=$Name" "-storepass:env" TAPESTRY_NEW_PASSWORD "-keypass:env" TAPESTRY_NEW_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw "keytool could not create the key." }
    }

    & $keytool -list -keystore $store -alias tapestry "-storepass:env" TAPESTRY_NEW_PASSWORD | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "The password in $details does not open $store. Restore both from your backup." }

    Save-Secret TAPESTRY_KEYSTORE_BASE64 ([Convert]::ToBase64String([IO.File]::ReadAllBytes($store)))
    Save-Secret TAPESTRY_KEYSTORE_PASSWORD $env:TAPESTRY_NEW_PASSWORD
}
finally { Remove-Item Env:\TAPESTRY_NEW_PASSWORD -ErrorAction SilentlyContinue }

Write-Host ""
Write-Host "Done. The key is in $Folder and in the repo's Actions secrets."
Write-Host "Back up that folder somewhere private now. Without it, nobody can update an installed copy of Tapestry."
