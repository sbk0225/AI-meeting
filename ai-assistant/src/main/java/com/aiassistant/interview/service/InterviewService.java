package com.aiassistant.interview.service;

import com.aiassistant.interview.model.*;
import com.aiassistant.interview.repository.InterviewSessionRepository;
import com.aiassistant.interview.repository.PositionRepository;
import com.aiassistant.interview.repository.QuestionBankRepository;
import com.aiassistant.interview.repository.ResumeRepository;
import com.aiassistant.interview.service.InterviewAIService.AnswerEvaluation;
import com.aiassistant.interview.service.InterviewAIService.QuestionCandidate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewService {

    private final MongoTemplate mongoTemplate;
    private final ResumeRepository resumeRepository;
    private final PositionRepository positionRepository;
    private final QuestionBankRepository questionBankRepository;
    private final InterviewSessionRepository sessionRepository;
    private final InterviewAIService interviewAIService;

    public InterviewSession createSession(Long userId, String resumeId, String positionCode) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new IllegalArgumentException("简历不存在"));

        if (resume.getParsed() == null) {
            throw new IllegalArgumentException("简历尚未解析，请先解析简历");
        }

        Position position = positionRepository.findByCode(positionCode)
                .orElseThrow(() -> new IllegalArgumentException("职位不存在: " + positionCode));

        List<QuestionBank> candidates = questionBankRepository
                .findByTagsInAndPosition(resume.getParsed().getSkills(), positionCode);
        if (candidates.isEmpty()) {
            candidates = questionBankRepository.findByPosition(positionCode);
        }
        if (candidates.isEmpty()) {
            candidates = questionBankRepository.findAll();
        }

        List<QuestionCandidate> selected = interviewAIService.selectQuestions(
                candidates, resume.getParsed(), position.getName(), "junior");

        // 确保 AI 至少返回 3 个问题，否则使用 fallback
        if (selected == null || selected.size() < 3) {
            log.warn("AI 生成问题数量不足: {}, 使用 fallback", selected == null ? 0 : selected.size());
            selected = fallbackQuestions(candidates, 10);
        }

        InterviewSession session = new InterviewSession();
        session.setUserId(userId);
        session.setResumeId(resumeId);
        session.setJobPosition(position.getName());
        session.setStatus("pending");
        session.setDifficulty("junior");
        session.setCurrentRound(0);

        List<InterviewRound> rounds = new ArrayList<>();
        int roundCount = Math.min(selected.size(), 10);
        for (int i = 0; i < roundCount; i++) {
            QuestionCandidate qc = selected.get(i);
            InterviewRound round = new InterviewRound();
            round.setRoundNumber(i + 1);
            round.setQuestionId(qc.getQuestionId());
            round.setQuestion(qc.getAdaptedContent());
            round.setCategory(qc.getCategory());
            round.setDifficulty(qc.getDifficulty());
            round.setHasFollowUp(false);
            rounds.add(round);
        }
        session.setRounds(rounds);
        session.setUpdatedAt(LocalDateTime.now());

        mongoTemplate.save(session);
        log.info("创建面试会话: sessionId={}, position={}, rounds={}",
                session.getId(), position.getName(), rounds.size());

        return session;
    }

    public InterviewSession getSession(String sessionId, Long userId) {
        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new IllegalArgumentException("面试会话不存在"));
    }

    public InterviewRound getCurrentRound(InterviewSession session) {
        int idx = session.getCurrentRound();
        if (idx < 0 || idx >= session.getRounds().size()) {
            return null;
        }
        return session.getRounds().get(idx);
    }

    public InterviewSession submitAnswer(String sessionId, Long userId, String answer) {
        InterviewSession session = getSession(sessionId, userId);

        if (!"pending".equals(session.getStatus()) && !"in_progress".equals(session.getStatus())) {
            throw new IllegalArgumentException("面试已结束");
        }

        if (session.getStartedAt() == null) {
            session.setStartedAt(LocalDateTime.now());
            session.setStatus("in_progress");
        }

        InterviewRound round = getCurrentRound(session);
        if (round == null) {
            throw new IllegalArgumentException("没有当前题目");
        }

        round.setUserAnswer(answer);
        round.setAnsweredAt(LocalDateTime.now());

        Resume resume = resumeRepository.findById(session.getResumeId())
                .orElseThrow(() -> new IllegalArgumentException("简历不存在"));
        AnswerEvaluation evaluation = interviewAIService.evaluateAnswer(
                round.getQuestion(), answer, resume.getParsed(), round.getRoundNumber());

        round.setScore(evaluation.getScore());
        round.setAiEvaluation(evaluation.getEvaluation());

        if (evaluation.isNeedFollowUp() && evaluation.getFollowUpQuestion() != null) {
            round.setHasFollowUp(true);
            round.setFollowUpQuestion(evaluation.getFollowUpQuestion());
            session.setUpdatedAt(LocalDateTime.now());
            saveWithOptimisticLock(session);
            log.info("回答已提交，等待追问: sessionId={}, round={}", sessionId, round.getRoundNumber());
            return session;
        }

        adjustDifficulty(session, evaluation.getScore());

        if (!moveToNextRound(session)) {
            completeSession(session, resume.getParsed());
        }

        session.setUpdatedAt(LocalDateTime.now());
        saveWithOptimisticLock(session);
        return session;
    }

    public InterviewSession submitFollowUp(String sessionId, Long userId, String answer) {
        InterviewSession session = getSession(sessionId, userId);

        if (!"pending".equals(session.getStatus()) && !"in_progress".equals(session.getStatus())) {
            throw new IllegalArgumentException("面试已结束");
        }

        InterviewRound round = getCurrentRound(session);
        if (round == null || !round.isHasFollowUp() || round.getFollowUpQuestion() == null) {
            throw new IllegalArgumentException("当前没有追问");
        }

        round.setFollowUpAnswer(answer);

        Resume resume = resumeRepository.findById(session.getResumeId())
                .orElseThrow(() -> new IllegalArgumentException("简历不存在"));
        AnswerEvaluation evaluation = interviewAIService.evaluateFollowUp(
                round.getFollowUpQuestion(), answer, resume.getParsed());

        round.setFollowUpScore(evaluation.getScore());
        round.setFollowUpEvaluation(evaluation.getEvaluation());

        adjustDifficulty(session,
                (round.getScore() + evaluation.getScore()) / 2);

        if (!moveToNextRound(session)) {
            completeSession(session, resume.getParsed());
        }

        session.setUpdatedAt(LocalDateTime.now());
        saveWithOptimisticLock(session);
        log.info("追问已回答: sessionId={}, round={}, score={}",
                sessionId, round.getRoundNumber(), evaluation.getScore());
        return session;
    }

    private void adjustDifficulty(InterviewSession session, int score) {
        String current = session.getDifficulty();
        int level = "junior".equals(current) ? 0 : "mid".equals(current) ? 1 : 2;

        String newDifficulty = null;
        if (score >= 80 && level < 2) {
            newDifficulty = level == 0 ? "mid" : "senior";
        } else if (score < 60 && level > 0) {
            newDifficulty = level == 2 ? "mid" : "junior";
        }

        if (newDifficulty != null && !newDifficulty.equals(current)) {
            session.setDifficulty(newDifficulty);
            // 同步更新后续轮次的难度标签
            for (int i = session.getCurrentRound(); i < session.getRounds().size(); i++) {
                session.getRounds().get(i).setDifficulty(newDifficulty);
            }
            log.debug("难度调整: {} -> {}, 已更新剩余 {} 轮难度标签",
                    current, newDifficulty, session.getRounds().size() - session.getCurrentRound());
        }
    }

    private boolean moveToNextRound(InterviewSession session) {
        int next = session.getCurrentRound() + 1;
        if (next >= session.getRounds().size()) {
            return false;
        }
        session.setCurrentRound(next);
        return true;
    }

    private void completeSession(InterviewSession session, ResumeParsedData resume) {
        session.setStatus("completed");
        session.setCompletedAt(LocalDateTime.now());

        Position position = positionRepository.findByName(session.getJobPosition()).orElse(null);
        List<String> dimensions = position != null && position.getRadarDimensions() != null
                ? position.getRadarDimensions()
                : List.of("技术深度", "系统设计", "问题解决", "项目经验", "沟通表达");

        InterviewResult result = interviewAIService.generateReport(
                session.getRounds(), session.getJobPosition(), dimensions);

        session.setResult(result);

        log.info("面试完成: sessionId={}, totalScore={}, level={}",
                session.getId(), result.getTotalScore(), result.getLevel());
    }

    public InterviewResult getReport(String sessionId, Long userId) {
        InterviewSession session = getSession(sessionId, userId);
        if (session.getResult() == null) {
            throw new IllegalArgumentException("面试报告尚未生成");
        }
        return session.getResult();
    }

    public List<InterviewSession> getUserSessions(Long userId, int page, int size) {
        Query query = Query.query(Criteria.where("userId").is(userId))
                .with(Sort.by(Sort.Direction.DESC, "updatedAt"))
                .skip((long) (page - 1) * size)
                .limit(size);
        return mongoTemplate.find(query, InterviewSession.class);
    }

    public void deleteSession(String sessionId, Long userId) {
        InterviewSession session = getSession(sessionId, userId);
        mongoTemplate.remove(session);
        log.info("面试会话已删除: sessionId={}", sessionId);
    }

    private List<QuestionCandidate> fallbackQuestions(List<QuestionBank> candidates, int count) {
        List<QuestionCandidate> result = new ArrayList<>();
        for (int i = 0; i < Math.min(count, candidates.size()); i++) {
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

    private void saveWithOptimisticLock(InterviewSession session) {
        try {
            mongoTemplate.save(session);
        } catch (OptimisticLockingFailureException e) {
            log.warn("并发冲突，面试会话已被其他请求修改: sessionId={}", session.getId());
            throw new IllegalArgumentException("操作冲突，请重试");
        }
    }
}
