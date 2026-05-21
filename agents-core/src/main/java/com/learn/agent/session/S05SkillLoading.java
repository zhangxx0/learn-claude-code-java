package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.SkillLoader;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * S05: Skill Loading
 *
 * Two-layer skill injection that avoids bloating the system prompt:
 *   Layer 1 (cheap): skill names in system prompt (~100 tokens/skill)
 *   Layer 2 (on demand): full skill body in tool_result
 *
 * Key insight: "Don't put everything in the system prompt. Load on demand."
 */
public class S05SkillLoading {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final SkillLoader skillLoader;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();

    public S05SkillLoading() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        Path workDir = Path.of(System.getProperty("user.dir"));
        this.skillLoader = new SkillLoader(workDir.resolve("skills"));

        // Layer 1: skill metadata injected into system prompt
        this.system = "You are a coding agent at " + workDir + ".\n" +
                "Use load_skill to access specialized knowledge before tackling unfamiliar topics.\n\n" +
                "Skills available:\n" + skillLoader.getDescriptions();

        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(new LoadSkillTool());
    }

    private class LoadSkillTool implements Tool {
        @Override public String name() { return "load_skill"; }
        @Override public String description() { return "Load specialized knowledge by name."; }

        @Override
        public JsonNode inputSchema() {
            ObjectNode schema = mapper.createObjectNode();
            schema.put("type", "object");
            ObjectNode props = schema.putObject("properties");
            ObjectNode nameNode = props.putObject("name");
            nameNode.put("type", "string");
            nameNode.put("description", "Skill name to load");
            schema.putArray("required").add("name");
            return schema;
        }

        @Override
        public String execute(JsonNode input) {
            String skillName = input.get("name").asText();
            return skillLoader.getContent(skillName);
        }
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
            MessageRequest request = new MessageRequest();
            request.setSystem(system);
            request.setMessages(messages);
            request.setTools(tools.definitions());
            request.setMaxTokens(8000);

            MessageResponse response = client.createMessage(request);

            Map<String, Object> assistantMsg = new HashMap<>();
            assistantMsg.put("role", "assistant");
            assistantMsg.put("content", response.getContent());
            messages.add(assistantMsg);

            if (!response.isToolUse()) return;

            List<Map<String, Object>> results = new ArrayList<>();
            for (ContentBlock block : response.getContent()) {
                if (block.isToolUse()) {
                    String output = tools.execute(block.getName(), block.getInput());
                    System.out.println("> " + block.getName() + ":");
                    System.out.println(output.substring(0, Math.min(200, output.length())));
                    Map<String, Object> result = new HashMap<>();
                    result.put("type", "tool_result");
                    result.put("tool_use_id", block.getId());
                    result.put("content", output);
                    results.add(result);
                }
            }
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", results);
            messages.add(userMsg);
        }
    }

    public static void main(String[] args) throws Exception {
        S05SkillLoading agent = new S05SkillLoading();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms05 >> \033[0m");
            System.out.flush();
            if (!scanner.hasNextLine()) break;
            String query = scanner.nextLine().trim();
            if (query.isEmpty() || query.equalsIgnoreCase("q") || query.equalsIgnoreCase("exit")) break;
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", query);
            history.add(userMsg);
            agent.agentLoop(history);
            Map<String, Object> lastMsg = history.get(history.size() - 1);
            Object content = lastMsg.get("content");
            if (content instanceof List<?> blocks) {
                for (Object b : blocks) {
                    if (b instanceof ContentBlock cb && cb.isText()) System.out.println(cb.getText());
                }
            }
            System.out.println();
        }
    }
}
