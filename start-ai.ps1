param([ValidateSet('demo','mysql')][string]$Profile='demo')
$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
$javaCommand=if($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { (Get-Command java -ErrorAction Stop).Source }
$previousKey=$env:GMS_KEY
$prompted=$false
try {
    if(-not $env:GMS_KEY -and -not $env:GMS_API_KEY) {
        $secret=Read-Host 'GMS key (hidden input)' -AsSecureString
        $pointer=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
        try { $env:GMS_KEY=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
        finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer); $secret.Dispose() }
        $prompted=$true
        if([string]::IsNullOrWhiteSpace($env:GMS_KEY)) { throw 'GMS key is required.' }
    }
    Write-Host 'StudyMate GMS AI - Java 17+ required. Ctrl+C to stop.'
    Write-Host 'Swagger: http://localhost:8080/swagger-ui/index.html'
    & $javaCommand -jar (Join-Path $PSScriptRoot 'app/studymate.jar') "--spring.profiles.active=$Profile"
    if($LASTEXITCODE -ne 0) { throw 'Server failed to start. Check Java 17+, port and DB settings.' }
} finally {
    if($prompted) { $env:GMS_KEY=$previousKey }
}
