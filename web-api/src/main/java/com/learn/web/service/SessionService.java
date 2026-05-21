package com.learn.web.service;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SessionService {

    private static final List<Map<String, String>> SESSIONS;

    static {
        SESSIONS = new ArrayList<>();
        SESSIONS.add(makeSession("s01", "The Agent Loop", "The core while(tool_use) pattern", "The entire secret of an AI coding agent in one pattern."));
        SESSIONS.add(makeSession("s02", "Tool Use", "Multi-tool registration and dispatch", "The loop didn't change at all. I just added tools."));
        SESSIONS.add(makeSession("s03", "TodoWrite", "Task tracking with nag reminder", "The agent can track its own progress -- and I can see it."));
        SESSIONS.add(makeSession("s04", "Subagent", "Context isolation via child agents", "Process isolation gives context isolation for free."));
        SESSIONS.add(makeSession("s05", "Skill Loading", "Two-layer on-demand knowledge injection", "Don't put everything in the system prompt. Load on demand."));
        SESSIONS.add(makeSession("s06", "Context Compact", "Three-layer compression pipeline", "The agent can forget strategically and keep working forever."));
        SESSIONS.add(makeSession("s07", "Task System", "Persistent tasks with dependency graph", "State that survives compression -- because it's outside the conversation."));
        SESSIONS.add(makeSession("s08", "Background Tasks", "Non-blocking background execution", "Fire and forget -- the agent doesn't block while the command runs."));
        SESSIONS.add(makeSession("s09", "Agent Teams", "Multi-agent collaboration via inboxes", "Teammates that can talk to each other."));
        SESSIONS.add(makeSession("s10", "Team Protocols", "Shutdown and plan approval protocols", "Same request_id correlation pattern, two domains."));
        SESSIONS.add(makeSession("s11", "Autonomous Agents", "Idle polling and auto-claim", "The agent finds work itself."));
        SESSIONS.add(makeSession("s12", "Worktree Isolation", "Git worktree for parallel execution", "Isolate by directory, coordinate by task ID."));
    }

    private static Map<String, String> makeSession(String id, String title, String description, String insight) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("title", title);
        m.put("description", description);
        m.put("insight", insight);
        return m;
    }

    public List<Map<String, String>> getAllSessions() {
        return SESSIONS;
    }

    public Map<String, String> getSession(String id) {
        return SESSIONS.stream()
                .filter(s -> s.get("id").equals(id))
                .findFirst()
                .orElse(null);
    }

    public String getSessionSource(String id) {
        String className = switch (id) {
            case "s01" -> "S01AgentLoop";
            case "s02" -> "S02ToolUse";
            case "s03" -> "S03TodoWrite";
            case "s04" -> "S04Subagent";
            case "s05" -> "S05SkillLoading";
            case "s06" -> "S06ContextCompact";
            case "s07" -> "S07TaskSystem";
            case "s08" -> "S08BackgroundTasks";
            case "s09" -> "S09AgentTeams";
            case "s10" -> "S10TeamProtocols";
            case "s11" -> "S11AutonomousAgents";
            case "s12" -> "S12WorktreeTaskIsolation";
            default -> null;
        };
        if (className == null) return null;
        // Try to read from the actual source file on disk
        try {
            java.nio.file.Path sourceDir = java.nio.file.Path.of(System.getProperty("user.dir"))
                    .getParent().resolve("agents-core").resolve("src").resolve("main")
                    .resolve("java").resolve("com").resolve("learn").resolve("agent").resolve("session");
            java.nio.file.Path sourceFile = sourceDir.resolve(className + ".java");
            if (java.nio.file.Files.exists(sourceFile)) {
                return java.nio.file.Files.readString(sourceFile);
            }
        } catch (Exception e) { /* ignore */ }
        return "// Source not available. See agents-core/src/main/java/com/learn/agent/session/" + className + ".java";
    }
}
