#Requires -Version 7.3
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
if (!$env:JAVA_HOME) { throw 'Set JAVA_HOME to your JDK 21 installation.' }
$env:Path = "$env:JAVA_HOME/bin;$env:Path"
Push-Location $PSScriptRoot
try {
    New-Item -ItemType Directory -Force build/tests | Out-Null
    javac -encoding UTF-8 -d build/tests Test.java BackGuard.java PlanTest.java Coach.java Plan.java Ledger.java Vault.java
    java -ea -cp build/tests in.pocket.local.Test
} finally { Pop-Location }
