@ECHO OFF
SETLOCAL

set MAVEN_PROJECTBASEDIR=%~dp0
set WRAPPER_JAR="%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar"

if not exist %WRAPPER_JAR% (
  echo Maven wrapper jar not found: %WRAPPER_JAR%
  exit /b 1
)

set MAVEN_WRAPPER_MAIN=org.apache.maven.wrapper.MavenWrapperMain

java -Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR% -classpath %WRAPPER_JAR% %MAVEN_WRAPPER_MAIN% %*
if errorlevel 1 (
  exit /b 1
)

ENDLOCAL
