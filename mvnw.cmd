@echo off
setlocal
set "MAVEN_VERSION=3.9.11"
set "MAVEN_HOME=%~dp0.mvn\wrapper\dists\apache-maven-%MAVEN_VERSION%"
if exist "%MAVEN_HOME%\bin\mvn.cmd" goto run
echo Maven %MAVEN_VERSION% is not installed; downloading the official Apache distribution...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $base=Join-Path '%~dp0' '.mvn\wrapper\dists'; New-Item -ItemType Directory -Force -Path $base | Out-Null; $zip=Join-Path $base 'apache-maven-%MAVEN_VERSION%-bin.zip'; $url='https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/apache-maven-%MAVEN_VERSION%-bin.zip'; Invoke-WebRequest -Uri $url -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath $base -Force; Remove-Item -LiteralPath $zip -Force"
if errorlevel 1 exit /b 1
:run
pushd "%~dp0"
set "MAVEN_OPTS=%MAVEN_OPTS% -Dmaven.repo.local=.m2\repository"
"%MAVEN_HOME%\bin\mvn.cmd" %*
set "MAVEN_RESULT=%ERRORLEVEL%"
popd
exit /b %MAVEN_RESULT%
