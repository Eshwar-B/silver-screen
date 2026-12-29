# Copies the demo data to your TiDB Cloud database. It asks for the values on TiDB's "Connect" page.
# The password is typed into MySQL's own prompt: it is not shown, saved or logged.
param(
    [string]$HostName = (Read-Host 'Host (looks like gateway01.ap-southeast-1.prod.aws.tidbcloud.com)'),
    [string]$User = (Read-Host 'User name (ends in .root)'),
    [int]$Port = 4000,
    [string]$SslMode = 'VERIFY_IDENTITY',
    [switch]$NoPassword
)
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe'
$data = Join-Path $PSScriptRoot 'silver-screen-data.sql'

# MySQL needs the certificate authorities that Windows trusts, to check it really talks to TiDB
$authorities = Join-Path $env:TEMP 'windows-certificate-authorities.pem'
Get-ChildItem Cert:\LocalMachine\Root | ForEach-Object {
    '-----BEGIN CERTIFICATE-----'
    [Convert]::ToBase64String($_.RawData, 'InsertLineBreaks')
    '-----END CERTIFICATE-----'
} | Set-Content $authorities -Encoding ascii

$connection = @("--host=$($HostName.Trim())", "--port=$Port", "--user=$($User.Trim())", "--ssl-mode=$SslMode", '--connect-timeout=30', '--table')
if ($SslMode -like 'VERIFY*') { $connection += "--ssl-ca=$authorities" }
if (-not $NoPassword) { $connection += '--password' }

# One connection does everything, so the password is asked for once
$source = $data -replace '\\', '/'
$steps = "SELECT IF(EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema='silver_screen'), 'yes', 'no') AS 'data already there (then the next step stops)';",
         "source $source",
         "SELECT (SELECT COUNT(*) FROM movies) AS movies, (SELECT COUNT(*) FROM theatres) AS theatres, (SELECT COUNT(*) FROM shows) AS shows, (SELECT COUNT(*) FROM show_seat_inventory) AS seats_to_book;"
$steps -join "`n" | & $mysql --no-defaults @connection
if ($LASTEXITCODE -eq 0) { Write-Host 'Done. It is right when you see 44 movies and 290 shows.' -ForegroundColor Green }
else { Write-Host 'Stopped. The message above says why.' -ForegroundColor Red }
Remove-Item $authorities
