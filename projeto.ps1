
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("rodar", "testar")]
    [string]$Acao
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$JUNIT_VERSION = "1.11.3"
$JUNIT_JAR = "lib-test/junit-platform-console-standalone-$JUNIT_VERSION.jar"
$MVN = "mvn"

# Localiza o Maven
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    $MVN = "C:\Program Files\Apache\Maven\apache-maven-3.10.2\bin\mvn.cmd"

    if (-not (Test-Path $MVN)) {
        throw "Maven não encontrado. Verifique a instalação."
    }
}

# Baixa dependências da API
if (-not (Test-Path "lib")) {
    Write-Host ">> Baixando dependências da API..."
    & $MVN -B -q dependency:copy-dependencies "-DoutputDirectory=lib" "-DincludeScope=runtime"

    if ($LASTEXITCODE -ne 0) {
        throw "Erro ao baixar dependências."
    }
}

# Monta classpath
$LIBS = (Get-ChildItem "lib/*.jar" | ForEach-Object { $_.FullName }) -join ";"

# Compila projeto
Write-Host ">> Compilando o código..."
Remove-Item "out" -Recurse -Force -ErrorAction SilentlyContinue
New-Item "out" -ItemType Directory | Out-Null

$FONTES = Get-ChildItem "src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }

& javac -cp $LIBS -d out $FONTES

if ($LASTEXITCODE -ne 0) {
    throw "Erro na compilação."
}

if ($Acao -eq "rodar") {
    Write-Host ">> Subindo a API..."
    & java -cp "out;$LIBS" api.ApiServer
    exit $LASTEXITCODE
}

if ($Acao -eq "testar") {
    if (-not (Test-Path $JUNIT_JAR)) {
        Write-Host ">> Baixando o JUnit..."
        New-Item "lib-test" -ItemType Directory -Force | Out-Null

        Invoke-WebRequest `
            -Uri "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/$JUNIT_VERSION/junit-platform-console-standalone-$JUNIT_VERSION.jar" `
            -OutFile $JUNIT_JAR
    }

    Write-Host ">> Compilando os testes..."
    Remove-Item "out-test" -Recurse -Force -ErrorAction SilentlyContinue
    New-Item "out-test" -ItemType Directory | Out-Null

    $TESTES = Get-ChildItem "test" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }

    & javac -cp "out;$LIBS;$((Resolve-Path $JUNIT_JAR).Path)" -d out-test $TESTES

    if ($LASTEXITCODE -ne 0) {
        throw "Erro ao compilar os testes."
    }

    Write-Host ">> Executando os testes..."
    $env:DB_URL = "jdbc:postgresql://localhost:5432/banco_pix_test"
    & java -jar $JUNIT_JAR execute `
        --class-path "out;out-test;$LIBS" `
        --scan-class-path out-test `
        --reports-dir relatorio-testes `
        --disable-banner

    $codigoSaida = $LASTEXITCODE    
    Remove-Item Env:DB_URL -ErrorAction SilentlyContinue    

    if ($LASTEXITCODE -ne 0) {
        throw "Um ou mais testes falharam."
    }
}
