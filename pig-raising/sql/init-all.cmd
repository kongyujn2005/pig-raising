@echo off
chcp 65001 >nul
setlocal
rem ============================================================
rem 智慧养殖环境监控与预警系统 —— 一键建库脚本（Windows）
rem 作用：调用 mysql 客户端执行同目录 init-all.sql，
rem       一次完成 6 个库的建库、建表与演示数据导入
rem 用法：init-all.cmd            使用默认密码 123456
rem       init-all.cmd 你的密码    使用指定 root 密码
rem       set MYSQL_BIN=...       手动指定 mysql.exe 路径
rem 可重复执行：重复运行只会重置表结构与演示数据，不会报错
rem ============================================================

set "PASSWORD=%~1"
if "%PASSWORD%"=="" set "PASSWORD=123456"

if defined MYSQL_BIN goto :run

rem 1) 优先使用 PATH 中的 mysql.exe
for %%p in (mysql.exe) do if not "%%~$PATH:p"=="" set "MYSQL_BIN=%%~$PATH:p"
if defined MYSQL_BIN goto :run

rem 2) 依次探测常见安装路径
for %%d in (
  "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe"
  "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
  "C:\Program Files\MySQL\MySQL Server 5.7\bin\mysql.exe"
  "D:\tools\bin\mysql.exe"
  "E:\tools\bin\mysql.exe"
) do if not defined MYSQL_BIN if exist "%%~d" set "MYSQL_BIN=%%~d"
if defined MYSQL_BIN goto :run

echo [错误] 未找到 mysql.exe，请把 MySQL 的 bin 目录加入 PATH，
echo        或先执行：set MYSQL_BIN=完整路径\mysql.exe
exit /b 1

:run
echo 使用客户端：%MYSQL_BIN%
echo 导入脚本：  %~dp0init-all.sql
echo 目标实例：  localhost:3306  用户 root
echo.

rem 用 MYSQL_PWD 传密码，避免命令行明文密码告警；变量随 setlocal 结束自动失效
set "MYSQL_PWD=%PASSWORD%"
"%MYSQL_BIN%" -uroot --default-character-set=utf8mb4 < "%~dp0init-all.sql"
if errorlevel 1 (
  echo.
  echo [失败] 导入中断，请检查 MySQL 是否已启动、root 密码是否为 %PASSWORD%
  exit /b 1
)

echo.
echo [完成] 六个库已就绪：system_base / env_monitor / alert_workorder /
echo        device_control / farm_business / stat_report
endlocal
