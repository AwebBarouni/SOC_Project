# Lance toute la plateforme SANS Docker (chaque service dans sa propre fenetre).
# Utilisation (PowerShell, dans ce dossier) :   .\start-local.ps1
# Pour tout arreter : fermer les fenetres, ou  .\stop-local.ps1

$ErrorActionPreference = "Stop"
$racine = $PSScriptRoot

# ordre de demarrage : d'abord les 4 services, puis l'orchestrateur, la gateway et les capteurs
$services = @(
    "soap-dossier-service",
    "rest-rdv-service",
    "graphql-dashboard-service",
    "grpc-telemetry-service",
    "orchestrator-service",
    "api-gateway",
    "iot-sensor-simulator"
)

Write-Host "1) Compilation des services (mvn package)..." -ForegroundColor Cyan
foreach ($s in $services) {
    Write-Host "   - $s"
    Push-Location (Join-Path $racine $s)
    mvn -q package -DskipTests
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Echec de compilation de $s" }
    Pop-Location
}

Write-Host "2) Demarrage..." -ForegroundColor Cyan
foreach ($s in $services) {
    $jar = Get-ChildItem (Join-Path $racine "$s\target") -Filter "*.jar" | Where-Object { $_.Name -notlike "*.original" } | Select-Object -First 1
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$host.UI.RawUI.WindowTitle='$s'; java -jar '$($jar.FullName)'"
    Start-Sleep -Seconds 4
}

Write-Host ""
Write-Host "C'est parti ! Ouvrir http://localhost:8888 dans le navigateur." -ForegroundColor Green
Write-Host "  SOAP    : http://localhost:8091/ws/dossier?wsdl"
Write-Host "  REST    : http://localhost:8092/swagger-ui.html"
Write-Host "  GraphQL : http://localhost:8093/graphiql"
Write-Host "  gRPC    : localhost:9090 (BloomRPC : importer docs\telemetrie.proto)"
