@echo off
setlocal
set VERSION=9.9.3
set DIST=gradle-%VERSION%-bin.zip
set BASE=%USERPROFILE%\.gradle\nova-wrapper
set INSTALL_DIR=%BASE%\gradle-%VERSION%
set GRADLE_BIN=%INSTALL_DIR%\bin\gradle.bat

if not exist "%GRADLE_BIN%" (
  if not exist "%BASE%" mkdir "%BASE%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ErrorActionPreference='Stop'; $base='%BASE%'; $name='%DIST%'; $url='https://services.gradle.org/distributions/'+$name; $zip=Join-Path $base $name; $sha=Join-Path $base ($name+'.sha256'); Invoke-WebRequest $url -OutFile $zip; Invoke-WebRequest ($url+'.sha256') -OutFile $sha; $expected=(Get-Content $sha -Raw).Trim().Split()[0]; $actual=(Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant(); if ($actual -ne $expected) { throw 'Gradle distribution checksum mismatch' }; Expand-Archive -Path $zip -DestinationPath $base -Force; Remove-Item $zip,$sha -Force"
  if errorlevel 1 exit /b 1
)

call "%GRADLE_BIN%" %*
exit /b %ERRORLEVEL%
