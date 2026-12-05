param(
    [switch]$Setup
)

$ErrorActionPreference = 'Stop'

Push-Location -LiteralPath $PSScriptRoot
try {
    $java = $null
    if ($env:JAVA_HOME) {
        $java = Join-Path $env:JAVA_HOME 'bin\java.exe'
        if (-not (Test-Path -LiteralPath $java -PathType Leaf)) {
            throw 'JAVA_HOME does not point to a valid JDK.'
        }
    } else {
        $java = (Get-Command java.exe -ErrorAction SilentlyContinue).Source
    }
    if (-not $java) {
        throw 'Java was not found. Configure JAVA_HOME for JDK 17 or newer.'
    }

    $javaVersion = & $java --version
    $versionMatch = [regex]::Match(($javaVersion | Select-Object -First 1), '^(?:openjdk|java)\s+(\d+)')
    if ($LASTEXITCODE -ne 0 -or -not $versionMatch.Success) {
        throw 'Could not identify Java. Configure JAVA_HOME for JDK 17 or newer.'
    }
    if ([int]$versionMatch.Groups[1].Value -lt 17) {
        throw 'JDK 17 or newer is required. Check JAVA_HOME.'
    }

    if (-not (Test-NetConnection localhost -Port 3306 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
        throw 'MySQL is not listening on localhost:3306. Start MySQL and try again.'
    }

    if ($Setup) {
        $mysqlPath = (Get-Command mysql.exe -ErrorAction SilentlyContinue).Source
        if (-not $mysqlPath) {
            $installRoot = Join-Path $env:ProgramFiles 'MySQL'
            $mysqlPath = Get-ChildItem -LiteralPath $installRoot -Directory -Filter 'MySQL Server *' -ErrorAction SilentlyContinue |
                ForEach-Object { Join-Path $_.FullName 'bin\mysql.exe' } |
                Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } |
                Select-Object -First 1
        }
        if (-not $mysqlPath) {
            throw 'mysql.exe was not found. Add the MySQL Server bin directory to PATH.'
        }

        Write-Host 'Enter the local MySQL root password to load db/schema.sql.'
        & $mysqlPath -h localhost -P 3306 -u root -p --default-character-set=utf8mb4 -e 'source db/schema.sql'
        if ($LASTEXITCODE -ne 0) {
            throw 'Database setup failed. Check the MySQL output above.'
        }
    }

    $maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    if (-not $maven) {
        throw 'Maven was not found. Add the Maven bin directory to PATH.'
    }

    & $maven.Source -B clean package
    $jar = Join-Path $PSScriptRoot 'target\cmpe343-ecommerce-1.0.0.jar'
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $jar -PathType Leaf)) {
        throw 'Maven did not produce the application JAR.'
    }

    & chcp.com 65001 | Out-Null
    Write-Host 'At the application MySQL password prompt, enter 1234 for a fresh demo setup.'
    & $java '-Dfile.encoding=UTF-8' -jar $jar
    $appExit = $LASTEXITCODE
} finally {
    Pop-Location
}
exit $appExit
