<#
Creates the key that signs Tapestry and stores it as GitHub Actions secrets.
Run it once. Every future update must be signed with this same key, so back up the folder it makes.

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
if (Test-Path $store) { throw "A key already exists at $store. Not replacing it, because installed copies could never update again." }
gh repo view $Repo --json name | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Can't open $Repo with the GitHub CLI. Create the repo or run 'gh auth login' first." }

New-Item -ItemType Directory -Force $Folder | Out-Null
$letters = [char[]]"ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
$bytes = New-Object byte[] 40
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:TAPESTRY_NEW_PASSWORD = -join ($bytes | ForEach-Object { $letters[$_ % $letters.Length] })

try {
    # keytool reports progress on stderr, which PowerShell would otherwise treat as a failure.
    $ErrorActionPreference = "Continue"
    & $keytool -genkeypair -keystore $store -storetype PKCS12 -alias tapestry -keyalg RSA -keysize 4096 -validity 10950 `
        -dname "CN=$Name" "-storepass:env" TAPESTRY_NEW_PASSWORD "-keypass:env" TAPESTRY_NEW_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw "keytool could not create the key." }

    @(
        "storeFile=$($store -replace '\\', '/')"
        "storePassword=$env:TAPESTRY_NEW_PASSWORD"
        "keyAlias=tapestry"
        "keyPassword=$env:TAPESTRY_NEW_PASSWORD"
    ) | Set-Content -Encoding ascii (Join-Path $Folder "keystore.properties")

    gh secret set TAPESTRY_KEYSTORE_BASE64 --repo $Repo --body ([Convert]::ToBase64String([IO.File]::ReadAllBytes($store)))
    if ($LASTEXITCODE -ne 0) { throw "Could not save the key to GitHub. It is safe in $Folder." }
    gh secret set TAPESTRY_KEYSTORE_PASSWORD --repo $Repo --body $env:TAPESTRY_NEW_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw "Could not save the password to GitHub. It is safe in $Folder." }
}
finally { Remove-Item Env:\TAPESTRY_NEW_PASSWORD -ErrorAction SilentlyContinue }

Write-Host ""
Write-Host "Done. The key is in $Folder and in the repo's Actions secrets."
Write-Host "Back up that folder somewhere private now. Without it, nobody can update an installed copy of Tapestry."
