@echo off
cd /d "%~dp0"
if not exist paper.jar (
 echo Place these files beside paper.jar in your stopped server folder.
 pause
 exit /b 1
)
java -Djava.net.useSystemProxies=true -cp . PetCraftUpdate
if errorlevel 1 (
 echo Update setup failed. Check the message above.
 pause
 exit /b 1
)
java -Xms1G -Xmx3G -jar paper.jar --nogui
pause
