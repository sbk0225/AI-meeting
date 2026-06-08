package com.aiassistant.agent.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class SentimentAnalyzer {

    /**
     * 简单的关键词情感分析
     * 生产环境应使用 glm-5.1 多模态模型进行深度分析
     */
    public Map<String, Object> analyze(String text) {
        Map<String, Object> result = new HashMap<>();

        // 简化实现: 关键词打分
        int positiveScore = countKeywords(text, new String[]{
                "喜欢", "好", "棒", "优秀", "不错", "感谢", "开心", "满意"
        });
        int negativeScore = countKeywords(text, new String[]{
                "讨厌", "差", "糟糕", "不好", "生气", "伤心", "失望"
        });

        double sentimentScore = 0.5;
        if (positiveScore > 0 || negativeScore > 0) {
            sentimentScore = (double) positiveScore / (positiveScore + negativeScore);
        }

        result.put("score", sentimentScore);
        result.put("label", sentimentScore > 0.6 ? "positive"
                : sentimentScore < 0.4 ? "negative" : "neutral");
        result.put("positive_keywords", positiveScore);
        result.put("negative_keywords", negativeScore);

        log.debug("情感分析结果: score={}", sentimentScore);
        return result;
    }

    private int countKeywords(String text, String[] keywords) {
        int count = 0;
        for (String keyword : keywords) {
            int idx = 0;
            while ((idx = text.indexOf(keyword, idx)) != -1) {
                count++;
                idx += keyword.length();
            }
        }
        return count;
    }
}