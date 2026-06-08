package com.aiassistant.agent.service;

import com.aiassistant.agent.model.Agent;
import com.aiassistant.chat.model.Conversation;
import com.aiassistant.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentChatService {

    private final AgentService agentService;
    private final ChatService chatService;

    public Conversation createAgentSession(Long userId, String agentId, String title) {
        Agent agent = agentService.getAgent(agentId);
        return chatService.createSession(userId, title, "agent", agentId);
    }

    public Flux<String> sendAgentMessage(String sessionId, Long userId,
                                         String content, String agentId) {
        Agent agent = agentService.getAgent(agentId);

        String contextualContent = String.format(
                "[系统指令: %s]\n[角色: %s, 性格: %s]\n用户: %s",
                agent.getSystemPrompt(), agent.getName(),
                agent.getPersonality(), content);

        return chatService.sendMessage(sessionId, userId, contextualContent, agent.getModel());
    }
}
