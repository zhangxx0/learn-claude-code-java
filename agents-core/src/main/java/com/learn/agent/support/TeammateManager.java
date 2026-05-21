package com.learn.agent.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.model.*;
import com.learn.agent.tool.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TeammateManager: persistent named agents with config.json.
 * Each teammate runs its own agent loop in a separate thread.
 */
public class TeammateManager {
    private final Path teamDir;
    private final Path configPath;
    private final AnthropicClient client;
    private final MessageBus bus;
    private final Path workDir;
    private final ObjectMapper mapper = new ObjectMapper();
    private Map<String, Object> config;
    private final Map<String, Thread> threads = new ConcurrentHashMap<>();

    public TeammateManager(Path teamDir, AnthropicClient client, MessageBus bus, Path workDir) {
        this.teamDir = teamDir;
        this.configPath = teamDir.resolve("config.json");
        this.client = client;
        this.bus = bus;
        this.workDir = workDir;
        try { Files.createDirectories(teamDir); } catch (IOException e) { /* ignore */ }
        this.config = loadConfig();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> loadConfig() {
        if (Files.exists(configPath)) {
            try {
                return mapper.readValue(Files.readString(configPath), Map.class);
            } catch (IOException e) { /* ignore */ }
        }
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("team_name", "default");
        c.put("members", new ArrayList<>());
        return c;
    }

    private void saveConfig() {
        try {
            Files.writeString(configPath, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(config));
        } catch (IOException e) { /* ignore */ }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> findMember(String name) {
        List<Map<String, Object>> members = (List<Map<String, Object>>) config.get("members");
        for (Map<String, Object> m : members) {
            if (name.equals(m.get("name"))) return m;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public String spawn(String name, String role, String prompt) {
        Map<String, Object> member = findMember(name);
        if (member != null) {
            String status = (String) member.get("status");
            if (!"idle".equals(status) && !"shutdown".equals(status)) {
                return "Error: '" + name + "' is currently " + status;
            }
            member.put("status", "working");
            member.put("role", role);
        } else {
            member = new LinkedHashMap<>();
            member.put("name", name);
            member.put("role", role);
            member.put("status", "working");
            ((List<Map<String, Object>>) config.get("members")).add(member);
        }
        saveConfig();
        Thread thread = new Thread(() -> teammateLoop(name, role, prompt), "teammate-" + name);
        thread.setDaemon(true);
        threads.put(name, thread);
        thread.start();
        return "Spawned '" + name + "' (role: " + role + ")";
    }

    private void teammateLoop(String name, String role, String prompt) {
        String sysPrompt = "You are '" + name + "', role: " + role + ", at " + workDir + ". " +
                "Use send_message to communicate. Complete your task.";
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "user", "content", prompt));

        List<ToolDefinition> tools = teammateToolDefs();

        for (int i = 0; i < 50; i++) {
            // Check inbox
            List<Map<String, Object>> inbox = bus.readInbox(name);
            for (Map<String, Object> msg : inbox) {
                messages.add(Map.of("role", "user", "content", mapper.valueToTree(msg).toString()));
            }
            try {
                MessageRequest request = new MessageRequest();
                request.setSystem(sysPrompt);
                request.setMessages(messages);
                request.setTools(tools);
                request.setMaxTokens(8000);

                MessageResponse response = client.createMessage(request);
                Map<String, Object> assistantMsg = new HashMap<>();
                assistantMsg.put("role", "assistant");
                assistantMsg.put("content", response.getContent());
                messages.add(assistantMsg);

                if (!response.isToolUse()) break;

                List<Map<String, Object>> results = new ArrayList<>();
                for (ContentBlock block : response.getContent()) {
                    if (block.isToolUse()) {
                        String output = execTeammateTool(name, block.getName(), block.getInput());
                        System.out.println("  [" + name + "] " + block.getName() + ": " + output.substring(0, Math.min(120, output.length())));
                        Map<String, Object> result = new HashMap<>();
                        result.put("type", "tool_result");
                        result.put("tool_use_id", block.getId());
                        result.put("content", output);
                        results.add(result);
                    }
                }
                messages.add(Map.of("role", "user", "content", results));
            } catch (Exception e) {
                break;
            }
        }
        Map<String, Object> member = findMember(name);
        if (member != null && !"shutdown".equals(member.get("status"))) {
            member.put("status", "idle");
            saveConfig();
        }
    }

    private String execTeammateTool(String sender, String toolName, com.fasterxml.jackson.databind.JsonNode args) {
        return switch (toolName) {
            case "bash" -> new BashTool(workDir).execute(args);
            case "read_file" -> new ReadFileTool(workDir).execute(args);
            case "write_file" -> new WriteFileTool(workDir).execute(args);
            case "edit_file" -> new EditFileTool(workDir).execute(args);
            case "send_message" -> bus.send(sender, args.get("to").asText(), args.get("content").asText(),
                    args.has("msg_type") ? args.get("msg_type").asText() : "message");
            case "read_inbox" -> {
                try { yield mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bus.readInbox(sender)); }
                catch (Exception e) { yield "Error: " + e.getMessage(); }
            }
            default -> "Unknown tool: " + toolName;
        };
    }

    private List<ToolDefinition> teammateToolDefs() {
        ObjectMapper m = new ObjectMapper();
        List<ToolDefinition> defs = new ArrayList<>();
        defs.addAll(new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .definitions());
        // send_message
        var sendSchema = m.createObjectNode(); sendSchema.put("type", "object");
        var sendProps = sendSchema.putObject("properties");
        sendProps.putObject("to").put("type", "string");
        sendProps.putObject("content").put("type", "string");
        var msgTypeNode = sendProps.putObject("msg_type"); msgTypeNode.put("type", "string");
        var enumArr = msgTypeNode.putArray("enum");
        MessageBus.getValidMsgTypes().forEach(enumArr::add);
        sendSchema.putArray("required").add("to").add("content");
        defs.add(new ToolDefinition("send_message", "Send message to a teammate.", sendSchema));
        // read_inbox
        var inboxSchema = m.createObjectNode(); inboxSchema.put("type", "object"); inboxSchema.putObject("properties");
        defs.add(new ToolDefinition("read_inbox", "Read and drain your inbox.", inboxSchema));
        return defs;
    }

    @SuppressWarnings("unchecked")
    public String listAll() {
        List<Map<String, Object>> members = (List<Map<String, Object>>) config.get("members");
        if (members.isEmpty()) return "No teammates.";
        StringBuilder sb = new StringBuilder("Team: " + config.get("team_name") + "\n");
        for (Map<String, Object> m : members) {
            sb.append("  ").append(m.get("name")).append(" (").append(m.get("role")).append("): ").append(m.get("status")).append("\n");
        }
        return sb.toString().trim();
    }

    @SuppressWarnings("unchecked")
    public List<String> memberNames() {
        List<Map<String, Object>> members = (List<Map<String, Object>>) config.get("members");
        return members.stream().map(m -> (String) m.get("name")).toList();
    }
}
