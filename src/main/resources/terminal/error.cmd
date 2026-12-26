@echo off
rem Sets the language of the Exit Code Roast notifications: error in english, error in korea

if /i "%*"=="in english" (
    >"%~dp0..\language" echo en
    echo Fine. From now on you fail in English.
) else if /i "%*"=="in korea" (
    >"%~dp0..\language" echo ko
    echo Fine. From now on you fail in Korean.
) else if /i "%*"=="in korean" (
    >"%~dp0..\language" echo ko
    echo Fine. From now on you fail in Korean.
) else (
    echo Usage: error in english ^| error in korea 1>&2
    exit /b 2
)
