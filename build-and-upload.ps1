# ================================
# 指尖生花 APK 自动打包 + 上传脚本
# ================================

$ServerUser = "ubuntu"
$ServerIp = "49.232.151.194"

# 本地 release APK 路径
$ApkPath = ".\app\release\app-release.apk"

# 服务器保存路径
$RemotePath = "~/ppcut/app-download/download/app-release.apk"

Write-Host "======================================" -ForegroundColor Cyan
Write-Host "开始打包 release APK..." -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan

Write-Host "正在检查 APK 文件..." -ForegroundColor Cyan

if (!(Test-Path $ApkPath)) {
    Write-Host "没有找到 APK 文件：" -ForegroundColor Red
    Write-Host $ApkPath -ForegroundColor Yellow
    Write-Host ""
    Write-Host "请检查 release 包是否生成，或者 APK 文件名是否不是 app-release.apk。" -ForegroundColor Yellow
    exit
}

Write-Host "找到 APK 文件：" -ForegroundColor Green
Write-Host $ApkPath -ForegroundColor Green

Write-Host ""
Write-Host "======================================" -ForegroundColor Cyan
Write-Host "开始上传 APK 到服务器..." -ForegroundColor Cyan
Write-Host "目标服务器：$ServerUser@$ServerIp" -ForegroundColor Cyan
Write-Host "目标路径：$RemotePath" -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan

# 上传 APK 到服务器
scp $ApkPath "$ServerUser@$ServerIp`:$RemotePath"

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "======================================" -ForegroundColor Green
    Write-Host "上传成功！" -ForegroundColor Green
} else {
    Write-Host ""
    Write-Host "上传失败！" -ForegroundColor Red
    Write-Host "请检查：" -ForegroundColor Yellow
    Write-Host "1. 服务器 IP 是否正确" -ForegroundColor Yellow
    Write-Host "2. SSH 是否能连接 ubuntu@49.232.151.194" -ForegroundColor Yellow
    Write-Host "3. 服务器目录 ~/ppcut/app-download/download 是否存在" -ForegroundColor Yellow
    Write-Host "4. 当前电脑是否有 scp 命令" -ForegroundColor Yellow
}