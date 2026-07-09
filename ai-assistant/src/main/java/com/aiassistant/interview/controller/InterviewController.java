package com.aiassistant.interview.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.aiassistant.common.ApiResponse;
import com.aiassistant.interview.model.InterviewResult;
import com.aiassistant.interview.model.InterviewRound;
import com.aiassistant.interview.model.InterviewSession;
import com.aiassistant.interview.model.Position;
import com.aiassistant.interview.repository.PositionRepository;
import com.aiassistant.interview.service.InterviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "AI面试", description = "智能面试流程、AI评分、报告生成")
@RestController
@RequestMapping("/api/v1/interview")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;
    private final PositionRepository positionRepository;

    @Operation(summary = "获取职位列表")
    @GetMapping("/positions")
    public ApiResponse<List<Position>> getPositions() {
        return ApiResponse.success(positionRepository.findByEnabledTrue());
    }

    @Operation(summary = "创建面试会话")
    @PostMapping("/sessions")
    public ApiResponse<Map<String, Object>> createSession(
            @Valid @RequestBody CreateSessionRequest request) {
        long userId = StpUtil.getLoginIdAsLong();
        InterviewSession session = interviewService.createSession(
                userId, request.getResumeId(), request.getPositionCode());

        return ApiResponse.success(buildSessionResponse(session));
    }

    @Operation(summary = "获取面试详情")
    @GetMapping("/sessions/{sessionId}")
    public ApiResponse<Map<String, Object>> getSession(@PathVariable String sessionId) {
        long userId = StpUtil.getLoginIdAsLong();
        InterviewSession session = interviewService.getSession(sessionId, userId);
        return ApiResponse.success(buildSessionResponse(session));
    }

    @Operation(summary = "提交回答")
    @PostMapping("/sessions/{sessionId}/answer")
    public ApiResponse<Map<String, Object>> submitAnswer(
            @PathVariable String sessionId,
            @Valid @RequestBody AnswerRequest request) {
        long userId = StpUtil.getLoginIdAsLong();
        InterviewSession session = interviewService.submitAnswer(sessionId, userId, request.getAnswer());
        return ApiResponse.success(buildSessionResponse(session));
    }

    @Operation(summary = "提交追问回答")
    @PostMapping("/sessions/{sessionId}/follow-up")
    public ApiResponse<Map<String, Object>> submitFollowUp(
            @PathVariable String sessionId,
            @Valid @RequestBody AnswerRequest request) {
        long userId = StpUtil.getLoginIdAsLong();
        InterviewSession session = interviewService.submitFollowUp(sessionId, userId, request.getAnswer());
        return ApiResponse.success(buildSessionResponse(session));
    }

    @Operation(summary = "获取面试报告")
    @GetMapping("/sessions/{sessionId}/report")
    public ApiResponse<InterviewResult> getReport(@PathVariable String sessionId) {
        long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(interviewService.getReport(sessionId, userId));
    }

    @Operation(summary = "获取面试历史列表")
    @GetMapping("/sessions")
    public ApiResponse<Map<String, Object>> listSessions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        long userId = StpUtil.getLoginIdAsLong();
        List<InterviewSession> sessions = interviewService.getUserSessions(userId, page, size);

        List<Map<String, Object>> items = sessions.stream().map(s -> {
            Map<String, Object> item = new HashMap<>();
            item.put("session_id", s.getId());
            item.put("position", s.getJobPosition());
            item.put("status", s.getStatus());
            item.put("difficulty", s.getDifficulty());
            item.put("round_count", s.getRounds() != null ? s.getRounds().size() : 0);
            item.put("current_round", s.getCurrentRound());
            item.put("updated_at", s.getUpdatedAt());
            item.put("created_at", s.getCreatedAt());
            return item;
        }).toList();

        return ApiResponse.success(Map.of(
                "items", items,
                "page", page,
                "size", size
        ));
    }

    @Operation(summary = "删除面试记录")
    @DeleteMapping("/sessions/{sessionId}")
    public ApiResponse<Void> deleteSession(@PathVariable String sessionId) {
        long userId = StpUtil.getLoginIdAsLong();
        interviewService.deleteSession(sessionId, userId);
        return ApiResponse.success(null);
    }

    private Map<String, Object> buildSessionResponse(InterviewSession session) {
        Map<String, Object> result = new HashMap<>();
        result.put("session_id", session.getId());
        result.put("resume_id", session.getResumeId());
        result.put("position", session.getJobPosition());
        result.put("status", session.getStatus());
        result.put("current_round", session.getCurrentRound());
        result.put("total_rounds", session.getRounds() != null ? session.getRounds().size() : 0);
        result.put("difficulty", session.getDifficulty());

        InterviewRound currentRound = interviewService.getCurrentRound(session);
        if (currentRound != null) {
            Map<String, Object> questionInfo = new HashMap<>();
            questionInfo.put("round_number", currentRound.getRoundNumber());
            questionInfo.put("question", currentRound.getQuestion());
            questionInfo.put("category", currentRound.getCategory());
            questionInfo.put("difficulty", currentRound.getDifficulty());

            // 当前轮已回答：返回 AI 评价（对话型面试官回复）
            if (currentRound.getUserAnswer() != null) {
                questionInfo.put("ai_evaluation", currentRound.getAiEvaluation());
                if (currentRound.isHasFollowUp()) {
                    questionInfo.put("follow_up_question", currentRound.getFollowUpQuestion());
                    questionInfo.put("waiting_follow_up", currentRound.getFollowUpAnswer() == null);
                }
            }

            // 当前轮未回答但上一轮已回答：携带上一轮的评价（用于无追问时切换到下一题的场景）
            if (currentRound.getUserAnswer() == null && session.getCurrentRound() > 0) {
                int prevIdx = session.getCurrentRound() - 1;
                if (prevIdx < session.getRounds().size()) {
                    InterviewRound prev = session.getRounds().get(prevIdx);
                    if (prev.getUserAnswer() != null) {
                        // 优先用追问评价，其次用主回答评价
                        String prevEval = prev.getFollowUpEvaluation() != null
                                ? prev.getFollowUpEvaluation()
                                : prev.getAiEvaluation();
                        questionInfo.put("prev_ai_evaluation", prevEval);
                    }
                }
            }

            result.put("current_question", questionInfo);
        }

        // 面试完成时，最后一轮 currentRound 为 null，需要返回最后一轮的评价供前端展示
        if ("completed".equals(session.getStatus()) && currentRound == null
                && session.getRounds() != null && !session.getRounds().isEmpty()) {
            InterviewRound lastRound = session.getRounds().get(session.getRounds().size() - 1);
            Map<String, Object> lastEvalInfo = new HashMap<>();
            String lastEval = lastRound.getFollowUpEvaluation() != null
                    ? lastRound.getFollowUpEvaluation()
                    : lastRound.getAiEvaluation();
            lastEvalInfo.put("prev_ai_evaluation", lastEval);
            result.put("current_question", lastEvalInfo);
        }

        if ("completed".equals(session.getStatus()) && session.getResult() != null) {
            result.put("result", session.getResult());
        }

        return result;
    }

    @Data
    public static class CreateSessionRequest {
        @NotBlank(message = "简历ID不能为空")
        private String resumeId;

        @NotBlank(message = "职位不能为空")
        private String positionCode;
    }

    @Data
    public static class AnswerRequest {
        @NotBlank(message = "回答不能为空")
        private String answer;
    }
}
