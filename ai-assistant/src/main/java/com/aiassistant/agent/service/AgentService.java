package com.aiassistant.agent.service;

import com.aiassistant.agent.model.Agent;
import com.aiassistant.agent.repository.AgentRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final AgentRepository agentRepository;

    @PostConstruct
    public void initDefaultAgents() {
        try {
            Agent interviewer = new Agent();
            interviewer.setName("面试官小助手");
            interviewer.setDescription("模拟技术面试场景，帮助您准备各类技术岗位面试");
            interviewer.setCategory("interview");
            interviewer.setPersonality("专业严谨");
            interviewer.setCapabilities(List.of("INTERVIEW", "EVALUATION"));
            interviewer.setModel("glm-5.1");
            interviewer.setSystemPrompt("你是一个专业的技术面试官，需要根据候选人的回答进行评分和反馈。");
            agentRepository.save(interviewer);

            Agent chatAssistant = new Agent();
            chatAssistant.setName("聊天助手");
            chatAssistant.setDescription("友好的对话伙伴，可以进行日常聊天和问答");
            chatAssistant.setCategory("chat");
            chatAssistant.setPersonality("友好热情");
            chatAssistant.setCapabilities(List.of("CHAT", "ROLE_PLAY"));
            chatAssistant.setModel("deepseek-v4-flash");
            chatAssistant.setSystemPrompt("你是一个友好的聊天助手，回答要热情、详细。");
            agentRepository.save(chatAssistant);

            log.info("初始化默认智能体完成");
        } catch (Exception e) {
            log.info("默认智能体已存在，跳过初始化: {}", e.getMessage());
        }
    }

    public List<Agent> getAgents(String category) {
        if (category != null && !category.isBlank()) {
            return agentRepository.findByCategory(category);
        }
        return agentRepository.findByEnabledTrue();
    }

    public Agent getAgent(String agentId) {
        return agentRepository.findById(agentId)
                .orElseThrow(() -> new IllegalArgumentException("智能体不存在"));
    }

    public Agent saveAgent(Agent agent) {
        return agentRepository.save(agent);
    }
}