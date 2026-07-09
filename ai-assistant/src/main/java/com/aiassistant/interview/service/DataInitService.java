package com.aiassistant.interview.service;

import com.aiassistant.interview.model.Position;
import com.aiassistant.interview.model.QuestionBank;
import com.aiassistant.interview.repository.PositionRepository;
import com.aiassistant.interview.repository.QuestionBankRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataInitService {

    private final PositionRepository positionRepository;
    private final QuestionBankRepository questionBankRepository;

    @PostConstruct
    public void init() {
        initPositions();
        initQuestionBank();
    }

    private void initPositions() {
        if (positionRepository.count() > 0) {
            return;
        }

        List<Position> positions = Arrays.asList(
                createPosition("java_backend", "Java后端开发",
                        List.of("技术深度", "系统设计", "问题解决", "项目经验", "沟通表达"),
                        List.of("Java", "Spring", "MySQL", "Redis", "微服务", "分布式")),

                createPosition("frontend", "前端开发工程师",
                        List.of("技术深度", "UI感知力", "问题解决", "项目经验", "沟通表达"),
                        List.of("JavaScript", "Vue", "React", "CSS", "TypeScript", "Webpack")),

                createPosition("algorithm", "算法工程师",
                        List.of("算法能力", "数学基础", "问题解决", "项目经验", "沟通表达"),
                        List.of("算法", "数据结构", "机器学习", "Python", "深度学习")),

                createPosition("qa", "测试工程师",
                        List.of("测试方法", "自动化能力", "问题解决", "项目经验", "沟通表达"),
                        List.of("测试", "Selenium", "JMeter", "自动化测试", "性能测试")),

                createPosition("devops", "运维工程师",
                        List.of("技术深度", "系统运维", "问题解决", "项目经验", "沟通表达"),
                        List.of("Linux", "Docker", "Kubernetes", "CI/CD", "监控")),

                createPosition("product", "产品经理",
                        List.of("需求分析", "数据思维", "用户洞察", "项目经验", "沟通表达"),
                        List.of("产品设计", "需求分析", "数据分析", "用户研究", "原型设计")),

                createPosition("ui_designer", "UI设计师",
                        List.of("设计能力", "用户洞察", "工具熟练度", "项目经验", "沟通表达"),
                        List.of("UI设计", "交互设计", "Figma", "Sketch", "视觉设计"))
        );

        positionRepository.saveAll(positions);
        log.info("初始化职位数据: {} 个", positions.size());
    }

    private Position createPosition(String code, String name,
                                    List<String> radarDimensions,
                                    List<String> requiredTags) {
        Position p = new Position();
        p.setCode(code);
        p.setName(name);
        p.setRadarDimensions(radarDimensions);
        p.setRequiredTags(requiredTags);
        p.setEnabled(true);
        return p;
    }

    private void initQuestionBank() {
        if (questionBankRepository.count() > 0) {
            return;
        }

        List<QuestionBank> questions = Arrays.asList(
                // Java后端题目
                createQuestion("请介绍Java的四种引用类型及其应用场景", "技术基础",
                        List.of("Java", "JVM"), "java_backend", "junior"),
                createQuestion("HashMap和ConcurrentHashMap的区别是什么？它们分别适用于什么场景？", "技术基础",
                        List.of("Java", "集合", "并发"), "java_backend", "junior"),
                createQuestion("Spring Bean的生命周期是怎样的？请详细描述各个阶段。", "技术基础",
                        List.of("Spring", "IOC"), "java_backend", "junior"),
                createQuestion("MySQL索引的底层数据结构是什么？B+树有什么特点？", "技术基础",
                        List.of("MySQL", "索引"), "java_backend", "junior"),
                createQuestion("请解释Spring事务的传播机制，列举几种常用的传播行为。", "技术基础",
                        List.of("Spring", "事务"), "java_backend", "mid"),
                createQuestion("Redis有哪些数据结构？分别适用于什么场景？", "技术基础",
                        List.of("Redis", "缓存"), "java_backend", "junior"),
                createQuestion("请解释CAP理论，在实际项目中如何权衡？", "架构设计",
                        List.of("分布式", "架构"), "java_backend", "mid"),
                createQuestion("如何设计一个秒杀系统？需要考虑哪些关键点？", "架构设计",
                        List.of("高并发", "分布式", "限流"), "java_backend", "senior"),
                createQuestion("请描述一次你解决复杂技术问题的经历，包括问题分析、解决思路和最终结果。", "项目经验",
                        List.of(), "java_backend", "mid"),
                createQuestion("你如何看待微服务架构？它有哪些优缺点？", "架构设计",
                        List.of("微服务", "架构"), "java_backend", "mid"),
                createQuestion("如何进行数据库分库分表？有哪些策略？", "架构设计",
                        List.of("MySQL", "分库分表"), "java_backend", "senior"),
                createQuestion("请解释JVM的垃圾回收机制，常见的垃圾收集器有哪些？", "技术基础",
                        List.of("Java", "JVM", "GC"), "java_backend", "mid"),

                // 前端题目
                createQuestion("请解释JavaScript的事件循环机制。", "技术基础",
                        List.of("JavaScript", "异步"), "frontend", "junior"),
                createQuestion("Vue的响应式原理是什么？Vue2和Vue3有什么区别？", "技术基础",
                        List.of("Vue", "响应式"), "frontend", "junior"),
                createQuestion("请解释React的虚拟DOM和Diff算法。", "技术基础",
                        List.of("React", "虚拟DOM"), "frontend", "junior"),
                createQuestion("CSS盒模型是什么？标准盒模型和IE盒模型有什么区别？", "技术基础",
                        List.of("CSS", "盒模型"), "frontend", "junior"),
                createQuestion("如何优化前端性能？请列举几种常用的优化手段。", "技术基础",
                        List.of("性能优化", "前端"), "frontend", "mid"),
                createQuestion("请解释TypeScript中的类型系统，泛型如何使用？", "技术基础",
                        List.of("TypeScript", "类型"), "frontend", "mid"),
                createQuestion("如何设计一个前端组件库？需要考虑哪些方面？", "架构设计",
                        List.of("组件化", "架构"), "frontend", "senior"),
                createQuestion("请描述你做过的一个前端项目，遇到了哪些挑战？", "项目经验",
                        List.of(), "frontend", "mid"),

                // 算法题目
                createQuestion("请解释时间复杂度和空间复杂度的概念，并举几个例子。", "技术基础",
                        List.of("算法", "复杂度"), "algorithm", "junior"),
                createQuestion("常见的排序算法有哪些？请描述快速排序的原理。", "技术基础",
                        List.of("算法", "排序"), "algorithm", "junior"),
                createQuestion("请解释动态规划的思想，并举一个实际应用的例子。", "技术基础",
                        List.of("算法", "动态规划"), "algorithm", "mid"),
                createQuestion("什么是深度学习？它与机器学习有什么区别？", "技术基础",
                        List.of("深度学习", "机器学习"), "algorithm", "junior"),
                createQuestion("请解释梯度下降算法的原理。", "技术基础",
                        List.of("深度学习", "优化"), "algorithm", "mid"),
                createQuestion("如何评估一个机器学习模型的性能？", "技术基础",
                        List.of("机器学习", "评估"), "algorithm", "mid"),

                // 测试题目
                createQuestion("请解释黑盒测试和白盒测试的区别。", "技术基础",
                        List.of("测试", "测试方法"), "qa", "junior"),
                createQuestion("如何设计测试用例？有哪些常用的方法？", "技术基础",
                        List.of("测试", "测试用例"), "qa", "junior"),
                createQuestion("什么是自动化测试？有哪些常用的自动化测试工具？", "技术基础",
                        List.of("自动化测试", "Selenium"), "qa", "junior"),
                createQuestion("如何进行性能测试？需要关注哪些指标？", "技术基础",
                        List.of("性能测试", "JMeter"), "qa", "mid"),

                // 运维题目
                createQuestion("请解释Docker和虚拟机的区别。", "技术基础",
                        List.of("Docker", "容器"), "devops", "junior"),
                createQuestion("什么是CI/CD？如何搭建一个CI/CD流水线？", "技术基础",
                        List.of("CI/CD", "DevOps"), "devops", "mid"),
                createQuestion("请解释Kubernetes的核心概念：Pod、Service、Deployment。", "技术基础",
                        List.of("Kubernetes", "容器编排"), "devops", "mid"),
                createQuestion("如何监控一个分布式系统？有哪些关键指标？", "架构设计",
                        List.of("监控", "运维"), "devops", "senior"),

                // 产品经理题目
                createQuestion("如何进行需求分析？请描述你的方法论。", "技术基础",
                        List.of("需求分析", "产品"), "product", "junior"),
                createQuestion("如何判断一个需求的优先级？", "技术基础",
                        List.of("需求分析", "优先级"), "product", "junior"),
                createQuestion("请解释用户画像的概念，如何构建用户画像？", "技术基础",
                        List.of("用户研究", "用户画像"), "product", "mid"),
                createQuestion("如何进行数据分析？请描述一个你做过的数据分析案例。", "技术基础",
                        List.of("数据分析", "数据思维"), "product", "mid"),

                // UI设计师题目
                createQuestion("请解释设计系统的概念，它有什么价值？", "技术基础",
                        List.of("设计系统", "UI设计"), "ui_designer", "junior"),
                createQuestion("如何进行用户研究？有哪些常用的方法？", "技术基础",
                        List.of("用户研究", "用户洞察"), "ui_designer", "junior"),
                createQuestion("请解释响应式设计的原理，如何实现？", "技术基础",
                        List.of("响应式设计", "UI设计"), "ui_designer", "mid"),
                createQuestion("如何评估一个设计方案的好坏？", "技术基础",
                        List.of("设计评估", "UI设计"), "ui_designer", "mid"),

                // 通用行为面试题目（每个职位各一份）
                createQuestion("请做一个简单的自我介绍。", "行为面试",
                        List.of(), "java_backend", "junior"),
                createQuestion("你为什么选择这个职位？你对这个职位有什么理解？", "行为面试",
                        List.of(), "java_backend", "junior"),
                createQuestion("你如何保持技术持续学习？最近在学什么？", "行为面试",
                        List.of(), "java_backend", "junior"),
                createQuestion("请描述一次你与团队成员协作解决问题的经历。", "行为面试",
                        List.of(), "java_backend", "mid"),
                createQuestion("你遇到过最大的挑战是什么？如何克服的？", "行为面试",
                        List.of(), "java_backend", "mid"),

                createQuestion("请做一个简单的自我介绍。", "行为面试",
                        List.of(), "frontend", "junior"),
                createQuestion("你为什么选择前端开发？你对这个方向有什么理解？", "行为面试",
                        List.of(), "frontend", "junior"),
                createQuestion("你如何保持技术持续学习？最近在学什么？", "行为面试",
                        List.of(), "frontend", "junior"),
                createQuestion("请描述一次你与团队成员协作解决问题的经历。", "行为面试",
                        List.of(), "frontend", "mid"),
                createQuestion("你遇到过最大的挑战是什么？如何克服的？", "行为面试",
                        List.of(), "frontend", "mid"),

                createQuestion("请做一个简单的自我介绍。", "行为面试",
                        List.of(), "algorithm", "junior"),
                createQuestion("你为什么选择算法方向？你对这个方向有什么理解？", "行为面试",
                        List.of(), "algorithm", "junior"),
                createQuestion("你如何保持技术持续学习？最近在学什么？", "行为面试",
                        List.of(), "algorithm", "junior"),
                createQuestion("请描述一次你与团队成员协作解决问题的经历。", "行为面试",
                        List.of(), "algorithm", "mid"),
                createQuestion("你遇到过最大的挑战是什么？如何克服的？", "行为面试",
                        List.of(), "algorithm", "mid"),

                createQuestion("请做一个简单的自我介绍。", "行为面试",
                        List.of(), "qa", "junior"),
                createQuestion("你为什么选择测试方向？你对这个职位有什么理解？", "行为面试",
                        List.of(), "qa", "junior"),
                createQuestion("你如何保持技术持续学习？最近在学什么？", "行为面试",
                        List.of(), "qa", "junior"),
                createQuestion("请描述一次你与团队成员协作解决问题的经历。", "行为面试",
                        List.of(), "qa", "mid"),
                createQuestion("你遇到过最大的挑战是什么？如何克服的？", "行为面试",
                        List.of(), "qa", "mid"),

                createQuestion("请做一个简单的自我介绍。", "行为面试",
                        List.of(), "devops", "junior"),
                createQuestion("你为什么选择运维方向？你对这个职位有什么理解？", "行为面试",
                        List.of(), "devops", "junior"),
                createQuestion("你如何保持技术持续学习？最近在学什么？", "行为面试",
                        List.of(), "devops", "junior"),
                createQuestion("请描述一次你与团队成员协作解决问题的经历。", "行为面试",
                        List.of(), "devops", "mid"),
                createQuestion("你遇到过最大的挑战是什么？如何克服的？", "行为面试",
                        List.of(), "devops", "mid"),

                createQuestion("请做一个简单的自我介绍。", "行为面试",
                        List.of(), "product", "junior"),
                createQuestion("你为什么选择产品经理方向？你对这个职位有什么理解？", "行为面试",
                        List.of(), "product", "junior"),
                createQuestion("你如何保持对行业趋势的持续关注？最近有什么洞察？", "行为面试",
                        List.of(), "product", "junior"),
                createQuestion("请描述一次你与团队成员协作解决问题的经历。", "行为面试",
                        List.of(), "product", "mid"),
                createQuestion("你遇到过最大的挑战是什么？如何克服的？", "行为面试",
                        List.of(), "product", "mid"),

                createQuestion("请做一个简单的自我介绍。", "行为面试",
                        List.of(), "ui_designer", "junior"),
                createQuestion("你为什么选择UI设计方向？你对这个职位有什么理解？", "行为面试",
                        List.of(), "ui_designer", "junior"),
                createQuestion("你如何保持设计灵感和持续学习？最近在关注什么？", "行为面试",
                        List.of(), "ui_designer", "junior"),
                createQuestion("请描述一次你与团队成员协作解决问题的经历。", "行为面试",
                        List.of(), "ui_designer", "mid"),
                createQuestion("你遇到过最大的挑战是什么？如何克服的？", "行为面试",
                        List.of(), "ui_designer", "mid")
        );

        questionBankRepository.saveAll(questions);
        log.info("初始化题库数据: {} 题", questions.size());
    }

    private QuestionBank createQuestion(String content, String category,
                                        List<String> tags, String position, String difficulty) {
        QuestionBank q = new QuestionBank();
        q.setContent(content);
        q.setCategory(category);
        q.setTags(tags);
        q.setPosition(position);
        q.setDifficulty(difficulty);
        q.setUsageCount(0);
        q.setAvgScore(0);
        return q;
    }
}
