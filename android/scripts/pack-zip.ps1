$root = Split-Path -Parent $PSScriptRoot
$outZip = Join-Path (Split-Path -Parent $root) "material4-dev-upgrade-v3.0.0.zip"
$staging = Join-Path ([System.IO.Path]::GetTempPath()) "material4-dev-upgrade"
if (Test-Path $outZip) { Remove-Item $outZip -Force }
if (Test-Path $staging) { Remove-Item $staging -Recurse -Force }
# Copia sem as pastas geradas pela compilação, que passam de centenas de MB.
robocopy $root $staging /E /XD build .gradle .kotlin .idea /XF local.properties keystore.properties *.jks *.keystore /NFL /NDL /NJH /NJS | Out-Null
Compress-Archive -Path "$staging\*" -DestinationPath $outZip -Force
Remove-Item $staging -Recurse -Force
Write-Host "ZIP gerado em: $outZip"
exit 0
