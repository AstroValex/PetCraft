@echo off
setlocal
cd /d "%~dp0"
if not exist "paper.jar" (
  echo Extract this package beside your existing Paper 1.21.4 paper.jar.
  pause
  exit /b 1
)
if not exist "PetCraft2.jar" (
  echo Missing PetCraft2.jar. Extract the full ZIP first.
  pause
  exit /b 1
)
if not exist "Heartwood-Test\plugins" mkdir "Heartwood-Test\plugins"
if not exist "Heartwood-Test\server.properties" (
  >"Heartwood-Test\server.properties" echo server-ip=127.0.0.1
  >>"Heartwood-Test\server.properties" echo server-port=25566
  >>"Heartwood-Test\server.properties" echo online-mode=true
  >>"Heartwood-Test\server.properties" echo motd=PetCraft 2 - The Great Tree
  >>"Heartwood-Test\server.properties" echo view-distance=8
  >>"Heartwood-Test\server.properties" echo simulation-distance=5
  >>"Heartwood-Test\server.properties" echo spawn-protection=0
  >>"Heartwood-Test\server.properties" echo allow-flight=true
  >>"Heartwood-Test\server.properties" echo max-players=16
)
if not exist "Heartwood-Test\eula.txt" if exist "eula.txt" copy /Y "eula.txt" "Heartwood-Test\eula.txt" >nul
copy /Y "PetCraft2.jar" "Heartwood-Test\plugins\PetCraft2.jar" >nul || exit /b 1
cd Heartwood-Test || exit /b 1
echo Private playtest. Connect to 127.0.0.1:25566 when ready.
java -Xms1G -Xmx3G -jar "..\paper.jar" --nogui
pause
