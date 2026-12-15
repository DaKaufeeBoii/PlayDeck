param(
    [string]$Tag = ""
)

$ErrorActionPreference = "Stop"

if ($env:GIT_SSL_CAINFO -and -not $env:SSL_CERT_FILE) {
    $env:SSL_CERT_FILE = $env:GIT_SSL_CAINFO
}

Write-Host "[1/3] Building standalone PlayDeck-PC.exe locally..." -ForegroundColor Cyan
python -m PyInstaller --noconfirm --onefile --windowed --name PlayDeck-PC --collect-all vgamepad --distpath pc_companion --workpath build/pyinstaller_work --specpath build/pyinstaller_spec pc_companion/playdeck_pc.py

if (-not $Tag) {
    Write-Host "[2/3] Waiting for latest GitHub Actions APK workflow..." -ForegroundColor Cyan
    $runId = (gh run list --workflow build-apk.yml --limit 1 --json databaseId --jq '.[0].databaseId')
    if ($runId) {
        gh run watch $runId --exit-status
    }
    $Tag = (gh release list --limit 1 --json tagName --jq '.[0].tagName')
}

Write-Host "[3/3] Uploading PlayDeck-PC.exe to release $Tag..." -ForegroundColor Cyan
gh release upload $Tag pc_companion/PlayDeck-PC.exe --clobber
Write-Host "Done! Release $Tag now has both PlayDeck-Controller.apk and PlayDeck-PC.exe." -ForegroundColor Green
