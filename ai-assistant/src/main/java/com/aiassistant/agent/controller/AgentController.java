package com.aiassistant.agent.controller;

import com.aiassistant.agent.model.Agent;
import com.aiassistant.agent.service.AgentService;
import com.aiassistant.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "智能体", description = "角色扮演、个性化回应、智能体管理")
@RestController
@RequestMapping("/api/v1/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @Operation(summary = "获取智能体列表")
    @GetMapping
    public ApiResponse<List<Agent>> getAgents(
            @RequestParam(required = false) String category) {
        List<Agent> agents = agentService.getAgents(category);
        return ApiResponse.success(agents);
    }

    @Operation(summary = "获取智能体详情")
    @GetMapping("/{agentId}")
    public ApiResponse<Agent> getAgent(@PathVariable String agentId) {
        Agent agent = agentService.getAgent(agentId);
        return ApiResponse.success(agent);
    }
}
