@echo off
cd /d "%~dp0"
if not exist paper.jar goto missing
if not exist Grove-8.zip goto missing
if not exist PetCraft.jar goto missing
if exist "%APPDATA%\.minecraft\resourcepacks\" (
  if not exist "%APPDATA%\.minecraft\resourcepacks\Grove-8.zip" copy /b Grove-8.zip "%APPDATA%\.minecraft\resourcepacks\Grove-8.zip"
)
echo Enable Grove-8 in Minecraft Resource Packs and use /pet pack after joining.
java -Dpetcraft.local=true -cp . PetCraftUpdate
if errorlevel 1 goto failed
java -Dpetcraft.manualPack=true -Xms1G -Xmx3G -jar paper.jar --nogui
pause
exit /b
:missing
echo Extract the entire test package beside paper.jar.
:failed
pause
exit /b 1
