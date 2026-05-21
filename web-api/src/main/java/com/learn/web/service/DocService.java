package com.learn.web.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class DocService {
    private static final Path DOCS_DIR = Path.of(System.getProperty("user.dir")).getParent().resolve("docs").resolve("zh");

    public String getDoc(String id) {
        String fileName = switch (id) {
            case "s01" -> "s01-the-agent-loop.md";
            case "s02" -> "s02-tool-use.md";
            case "s03" -> "s03-todo-write.md";
            case "s04" -> "s04-subagent.md";
            case "s05" -> "s05-skill-loading.md";
            case "s06" -> "s06-context-compact.md";
            case "s07" -> "s07-task-system.md";
            case "s08" -> "s08-background-tasks.md";
            case "s09" -> "s09-agent-teams.md";
            case "s10" -> "s10-team-protocols.md";
            case "s11" -> "s11-autonomous-agents.md";
            case "s12" -> "s12-worktree-task-isolation.md";
            default -> null;
        };
        if (fileName == null) return null;
        try {
            Path filePath = DOCS_DIR.resolve(fileName);
            if (Files.exists(filePath)) {
                return Files.readString(filePath);
            }
        } catch (IOException e) { /* ignore */ }
        return "# " + id + "\n\nDocumentation not available.";
    }
}
