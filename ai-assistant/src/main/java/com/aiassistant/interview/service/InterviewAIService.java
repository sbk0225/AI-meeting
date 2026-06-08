package com.aiassistant.interview.service;

import com.aiassistant.common.ai.QianfanCodingService;
import com.aiassistant.interview.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewAIService {

    private final QianfanCodingService aiService;
    private final ObjectMapper objectMapper;

    @Data
    public static class QuestionCandidate {
        private String questionId;
        private String adaptedContent;
        private String category;
        private String difficulty;
    }

    @Data
    public static class AnswerEvaluation {
        private int score;
        private String evaluation;
        private boolean needFollowUp;
        private String followUpQuestion;
    }

    public List<QuestionCandidate> selectQuestions(
            List<QuestionBank> candidates,
            ResumeParsedData resume,
            String position,
            String currentDifficulty) {

        String candidateList = candidates.stream()
                .map(q -> String.format("- ID: %s, 内容: %s, 分类: %s, 难度: %s, 标签: %s",
                        q.getId(), q.getContent(), q.getCategory(), q.getDifficulty(), q.getTags()))
                .collect(Collectors.joining("\n"));

        String skills = resume.getSkills() != null ? String.join(", ", resume.getSkills()) : "未知";
        String projects = resume.getProjects() != null
                ? resume.getProjects().stream()
                    .map(p -> p.getName() + "(" + (p.getTechStack() != null ? String.join(",", p.getTechStack()) : "") + ")")
                    .collect(Collectors.joining("; "))
                : "无";

        String prompt = """
            你是资深面试官，请从候选题目中选出10个最适合该候选人的问题。

            【候选人信息】
            - 技术栈: %s
            - 项目经历: %s
            - 工作年限: %d年

            【面试职位】%s
            【当前难度】%s

            【候选题目】
            %s

            【要求】
            1. 优先选择与候选人技术栈匹配的题目
            2. 可适当改编题目使其与候选人项目经历相关
            3. 难度递进：前3题基础，中4题进阶，后3题综合
            4. 混合策略：第1-3题和第9-10题不追问，第4-8题可能追问

            返回JSON数组格式：
            [{"questionId":"xxx", "adaptedContent":"改编后内容", "category":"分类", "difficulty":"junior/mid/senior"}, ...]
            只返回JSON，不要其他内容。
            """.formatted(skills, projects, resume.getYearsOfExperience(), position, currentDifficulty, candidateList);

        try {
            String response = aiService.chat("deepseek-v4-pro", prompt, 4096);
            String json = extractJson(response);
            return objectMapper.readValue(json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, QuestionCandidate.class));

        } catch (Exception e) {
            log.error("题目筛选失败: {}", e.getMessage());
            return fallbackSelection(candidates);
        }
    }

    public AnswerEvaluation evaluateAnswer(
            String question,
            String answer,
            ResumeParsedData resume,
            int roundNumber) {

        String resumeContext = buildResumeContext(resume);

        String prompt = """
            你是一位有温度的面试官，正在和候选人进行自然对话式面试。请用真人面试官的口吻回应的回答。

            【当前问题】%s
            【候选人的回答】%s
            【简历背景】%s

            【面试进度】第%d题/共10题

            【追问规则】
            - 第1-3题和第9-10题：不追问
            - 第4-8题：根据回答质量决定是否追问

            【要求】
            evaluation字段请写成面试官对候选人说的自然语言，口语化、有温度，就像真实面试中的对话。
            举例：
            - 回答好时："嗯，说得很好。你刚才提到的那个项目很有代表性，能看出你确实有深入思考。"
            - 回答一般时："好的，我理解了。这块确实有一定难度，可能平时接触不多也能理解。"
            - 然后自然衔接到下一题或追问。
            不要让候选人感觉在被评分，而是在和一个有经验的同行交流。

            返回JSON格式（只返回JSON，不要其他内容）：
            {
                "score": 0-100分,
                "evaluation": "面试官的自然语言回应（口语化，像真实对话）",
                "needFollowUp": true/false,
                "followUpQuestion": "追问内容(如需追问)"
            }
            """.formatted(question, answer, resumeContext, roundNumber);

        try {
            String response = aiService.chat("deepseek-v4-flash", prompt, 2048);
            String json = extractJson(response);
            AnswerEvaluation evaluation = objectMapper.readValue(json, AnswerEvaluation.class);

            if (roundNumber <= 3 || roundNumber >= 9) {
                evaluation.setNeedFollowUp(false);
                evaluation.setFollowUpQuestion(null);
            }

            return evaluation;

        } catch (Exception e) {
            log.error("回答评价失败: {}", e.getMessage());
            AnswerEvaluation fallback = new AnswerEvaluation();
            fallback.setScore(60);
            fallback.setEvaluation("回答已收到，继续下一题。");
            fallback.setNeedFollowUp(false);
            return fallback;
        }
    }

    public AnswerEvaluation evaluateFollowUp(
            String followUpQuestion,
            String followUpAnswer,
            ResumeParsedData resume) {

        String resumeContext = buildResumeContext(resume);

        String prompt = """
            你是一位有温度的面试官，正在和候选人进行自然对话式面试。请用真人面试官的口吻回应候选人对追问的回答。

            【你的追问】%s
            【候选人对追问的回答】%s
            【简历背景】%s

            【要求】
            evaluation字段请写成面试官对候选人说的自然语言，口语化、有温度，就像真实面试中的对话。
            自然地肯定或引导候选人的回答，然后准备进入下一个话题。
            不要让候选人感觉在被评分，而是在和一个有经验的同行交流。

            返回JSON格式（只返回JSON，不要其他内容）：
            {
                "score": 0-100分,
                "evaluation": "面试官的自然语言回应",
                "needFollowUp": false,
                "followUpQuestion": null
            }
            """.formatted(followUpQuestion, followUpAnswer, resumeContext);

        try {
            String response = aiService.chat("deepseek-v4-flash", prompt, 2048);
            String json = extractJson(response);
            return objectMapper.readValue(json, AnswerEvaluation.class);

        } catch (Exception e) {
            log.error("追问评价失败: {}", e.getMessage());
            AnswerEvaluation fallback = new AnswerEvaluation();
            fallback.setScore(60);
            fallback.setEvaluation("追问已回答，继续下一题。");
            fallback.setNeedFollowUp(false);
            return fallback;
        }
    }

    public InterviewResult generateReport(
            List<InterviewRound> rounds,
            String position,
            List<String> radarDimensions) {

        String roundsSummary = rounds.stream()
                .map(r -> String.format("""
                    【第%d题】%s
                    回答: %s
                    评价: %s (得分: %d)
                    %s
                    """,
                        r.getRoundNumber(),
                        r.getQuestion(),
                        r.getUserAnswer(),
                        r.getAiEvaluation(),
                        r.getScore(),
                        r.isHasFollowUp()
                                ? String.format("追问: %s\n追问回答: %s (得分: %d)",
                                        r.getFollowUpQuestion(), r.getFollowUpAnswer(), r.getFollowUpScore())
                                : ""))
                .collect(Collectors.joining("\n"));

        String dimensions = String.join(", ", radarDimensions);

        String prompt = """
            根据以下面试记录生成完整报告。

            【面试职位】%s
            【雷达图维度】%s

            【面试记录】
            %s

            返回JSON格式：
            {
                "radarChart": {"维度1": 分数, "维度2": 分数, ...},
                "overallEvaluation": "总体评价",
                "highlights": ["亮点1", "亮点2"],
                "weaknesses": ["不足1", "不足2"],
                "nextSteps": ["建议1", "建议2"],
                "improvementPlan": "# 改进计划\\n## 短期目标\\n...\\n## 中期目标\\n...\\n## 长期目标\\n...",
                "totalScore": 综合分数,
                "level": "优秀/良好/一般/待提升"
            }

            要求：
            1. 雷达图每个维度0-100分
            2. 总分取各维度平均
            3. 改进计划用Markdown格式
            4. level根据总分判定: >=85优秀, >=70良好, >=60一般, <60待提升
            5. 只返回JSON，不要其他内容
            """.formatted(position, dimensions, roundsSummary);

        try {
            String response = aiService.chat("deepseek-v4-pro", prompt, 4096);
            String json = extractJson(response);
            InterviewResult result = objectMapper.readValue(json, InterviewResult.class);

            if (result.getRadarChart() == null) {
                result.setRadarChart(new HashMap<>());
                for (String dim : radarDimensions) {
                    result.getRadarChart().put(dim, 70);
                }
            }

            return result;

        } catch (Exception e) {
            log.error("报告生成失败: {}", e.getMessage());
            return fallbackReport(rounds, radarDimensions);
        }
    }

    private String buildResumeContext(ResumeParsedData resume) {
        if (resume == null) return "无简历信息";
        return String.format("技术栈: %s, 项目: %s",
                resume.getSkills() != null ? String.join(", ", resume.getSkills()) : "未知",
                resume.getProjects() != null && !resume.getProjects().isEmpty()
                        ? resume.getProjects().get(0).getName() : "无");
    }

    private List<QuestionCandidate> fallbackSelection(List<QuestionBank> candidates) {
        List<QuestionCandidate> result = new ArrayList<>();
        for (int i = 0; i < Math.min(10, candidates.size()); i++) {
            QuestionBank q = candidates.get(i);
            QuestionCandidate c = new QuestionCandidate();
            c.setQuestionId(q.getId());
            c.setAdaptedContent(q.getContent());
            c.setCategory(q.getCategory());
            c.setDifficulty(q.getDifficulty());
            result.add(c);
        }
        return result;
    }

    private InterviewResult fallbackReport(List<InterviewRound> rounds, List<String> dimensions) {
        InterviewResult result = new InterviewResult();
        Map<String, Integer> radar = new HashMap<>();
        for (String dim : dimensions) {
            radar.put(dim, 60);
        }
        result.setRadarChart(radar);
        result.setTotalScore(60);
        result.setLevel("一般");
        result.setOverallEvaluation("面试已完成，系统生成基础报告。");
        result.setHighlights(List.of("完成了面试流程"));
        result.setWeaknesses(List.of("建议加强技术深度"));
        result.setNextSteps(List.of("持续学习相关技术"));
        result.setImprovementPlan("# 改进计划\n## 短期\n复习基础知识\n## 中期\n完成项目实践");
        return result;
    }

    private String extractJson(String response) {
        if (response == null) return "{}";
        if (response.contains("```json")) {
            int start = response.indexOf("```json") + 7;
            int end = response.indexOf("```", start);
            if (end > start) return response.substring(start, end).trim();
        }
        if (response.contains("```")) {
            int start = response.indexOf("```") + 3;
            int end = response.indexOf("```", start);
            if (end > start) return response.substring(start, end).trim();
        }
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        start = response.indexOf('[');
        end = response.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        return response;
    }
}
