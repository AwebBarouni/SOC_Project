# Arrete tous les services lances par start-local.ps1 (en liberant leurs ports).
foreach ($port in 8091, 8092, 8093, 8094, 8888, 9090) {
    Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
        ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
}
# le simulateur de capteurs n'ecoute sur aucun port : on le retrouve par son jar
Get-CimInstance Win32_Process -Filter "Name='java.exe'" |
    Where-Object { $_.CommandLine -like "*iot-sensor-simulator*" } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Write-Host "Services arretes."
