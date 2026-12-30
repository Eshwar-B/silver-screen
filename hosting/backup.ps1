# Saves a copy of the database in the folder "backups", or puts such a copy back into a NEW database.
#   Save:    .\hosting\backup.ps1 -HostName gateway01....tidbcloud.com -User xxxx.root
#   Restore: add  -Restore .\backups\<file>.sql -Database <a new name>
# The password is asked once, hidden: it is not shown, saved or logged.
# Without anyone at the keyboard (a daily task): add  -PasswordFile <a private file with a line DB_PASSWORD=...>
# The files hold names, e-mail addresses and password hashes. Git ignores the folder; do not share it.
param(
    [string]$HostName = (Read-Host 'Host (looks like gateway01.ap-southeast-1.prod.aws.tidbcloud.com)'),
    [string]$User = (Read-Host 'User name (ends in .root)'),
    [string]$Database = 'silver_screen',
    [int]$Port = 4000,
    [string]$SslMode = 'VERIFY_IDENTITY',
    [string]$Restore,
    [int]$Keep = 14,
    [string]$PasswordFile,
    [switch]$NoPassword
)
if ($Database -notmatch '^\w+$') { throw 'The database name can only have letters, digits and _.' }
$programs = 'C:\Program Files\MySQL\MySQL Server 8.4\bin'
$folder = Join-Path (Split-Path $PSScriptRoot) 'backups'
$authorities = Join-Path $env:TEMP 'windows-certificate-authorities.pem'
$connection = @("--host=$($HostName.Trim())", "--port=$Port", "--user=$($User.Trim())", "--ssl-mode=$SslMode")
if ($SslMode -like 'VERIFY*') {
    # MySQL needs the certificate authorities that Windows trusts, to check it really talks to the database
    Get-ChildItem Cert:\LocalMachine\Root | ForEach-Object {
        '-----BEGIN CERTIFICATE-----'
        [Convert]::ToBase64String($_.RawData, 'InsertLineBreaks')
        '-----END CERTIFICATE-----'
    } | Set-Content $authorities -Encoding ascii
    $connection += "--ssl-ca=$authorities"
}
if ($PasswordFile) {
    $line = Get-Content $PasswordFile -ErrorAction Stop | Where-Object { $_ -like 'DB_PASSWORD=*' } | Select-Object -First 1
    if (-not $line) { throw "There is no line DB_PASSWORD=... in $PasswordFile." }
    $env:MYSQL_PWD = $line.Substring('DB_PASSWORD='.Length)
}
elseif (-not $NoPassword) {
    $env:MYSQL_PWD = (New-Object Net.NetworkCredential('', (Read-Host 'Password' -AsSecureString))).Password
}
# MySQL's programs read the password from MYSQL_PWD. It is on no command line and is taken away again below.

try {
    if ($Restore) {
        $file = (Resolve-Path $Restore -ErrorAction Stop).Path -replace '\\', '/'
        # Without IF NOT EXISTS, this stops when the database is already there, so nothing can be overwritten
        $steps = "CREATE DATABASE $Database CHARACTER SET utf8mb4;", "USE $Database;", "source $file",
                 "SELECT (SELECT COUNT(*) FROM users) AS users, (SELECT COUNT(*) FROM movies) AS movies, (SELECT COUNT(*) FROM shows) AS shows, (SELECT COUNT(*) FROM bookings) AS bookings;"
        $steps -join "`n" | & "$programs\mysql.exe" --no-defaults @connection --connect-timeout=30 --default-character-set=utf8mb4 --table
        if ($LASTEXITCODE -ne 0) { throw 'Not restored. The message above says why.' }
        Write-Host "Restored into $Database." -ForegroundColor Green
        return
    }
    New-Item -ItemType Directory -Force $folder | Out-Null
    $file = Join-Path $folder "$Database-$(Get-Date -Format 'yyyy-MM-dd-HHmmss').sql"
    # The copy has to show everything as it was at one moment, while the site keeps running.
    # MySQL does that with one transaction. TiDB ends that transaction early (at mysqldump's UNLOCK TABLES),
    # so there the copy reads the database as it was 5 seconds ago, through tidb_snapshot.
    $server = & "$programs\mysql.exe" --no-defaults @connection --connect-timeout=30 --batch --skip-column-names `
        -e "SELECT VERSION(), DATE_FORMAT(NOW() - INTERVAL 5 SECOND, '%Y-%m-%d %H:%i:%s')"
    if ($LASTEXITCODE -ne 0) { throw 'No copy was saved. The message above says why.' }
    $version, $moment = "$server" -split "`t"
    $tidb = $version -like '*TiDB*'
    $oneMoment = if ($tidb) { "--init-command=SET @@tidb_snapshot = '$moment'" } else { '--single-transaction' }
    & "$programs\mysqldump.exe" --no-defaults @connection $oneMoment --skip-lock-tables --set-gtid-purged=OFF `
        --no-tablespaces --column-statistics=0 --default-character-set=utf8mb4 --hex-blob "--result-file=$file" $Database
    # A copy that stopped halfway lacks this last line
    if ($LASTEXITCODE -ne 0 -or (Get-Content $file -Tail 1) -notlike '-- Dump completed*') {
        if (Test-Path $file) { Remove-Item $file }
        throw 'No copy was saved. The message above says why.'
    }
    Write-Host "Saved $file ($([Math]::Round((Get-Item $file).Length / 1KB)) KB)." -ForegroundColor Green
    if ($tidb) { Write-Host "It shows the database as it was at $moment on the database's clock." }
    Get-ChildItem $folder -Filter "$Database-*.sql" | Sort-Object Name -Descending | Select-Object -Skip $Keep | Remove-Item
}
finally {
    if (Test-Path $authorities) { Remove-Item $authorities }
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
