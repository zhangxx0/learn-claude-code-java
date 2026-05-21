@echo off
set JAVA_HOME=C:\Users\zhangxinxin4\.vscode\extensions\redhat.java-1.54.0-win32-x64\jre\21.0.10-win32-x86_64
set PATH=%JAVA_HOME%\bin;%PATH%

echo [Java Version]
java -version
echo.

if "%1"=="" goto menu
goto run_%1

:menu
echo ============================================
echo   learn-claude-code-java Launcher
echo ============================================
echo.
echo   [1] S01 Agent Loop
echo   [2] S02 Tool Use
echo   [3] S03 TodoWrite
echo   [4] S04 Subagent
echo   [5] S05 Skill Loading
echo   [6] S06 Context Compact
echo   [7] S07 Task System
echo   [8] S08 Background Tasks
echo   [9] S09 Agent Teams
echo   [10] S10 Team Protocols
echo   [11] S11 Autonomous Agents
echo   [12] S12 Worktree Isolation
echo   [13] Full Agent (all combined)
echo   [14] Web Backend (port 8080)
echo.
set /p choice=Select [1-14]: 
goto run_%choice%

:run_1
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S01AgentLoop
goto end

:run_2
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S02ToolUse
goto end

:run_3
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S03TodoWrite
goto end

:run_4
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S04Subagent
goto end

:run_5
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S05SkillLoading
goto end

:run_6
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S06ContextCompact
goto end

:run_7
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S07TaskSystem
goto end

:run_8
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S08BackgroundTasks
goto end

:run_9
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S09AgentTeams
goto end

:run_10
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S10TeamProtocols
goto end

:run_11
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S11AutonomousAgents
goto end

:run_12
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.session.S12WorktreeTaskIsolation
goto end

:run_13
mvn exec:java -pl agents-core -Dexec.mainClass=com.learn.agent.SFullAgent
goto end

:run_14
mvn spring-boot:run -pl web-api
goto end

:end
pause
