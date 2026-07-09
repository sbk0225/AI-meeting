package com.aiassistant.interview.service;

import com.aiassistant.common.ai.QianfanCodingService;
import com.aiassistant.interview.model.Resume;
import com.aiassistant.interview.model.ResumeParsedData;
import com.aiassistant.interview.repository.ResumeRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final QianfanCodingService aiService;
    private final ObjectMapper objectMapper;

    public Resume upload(Long userId, MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        String fileType = detectFileType(fileName);

        String rawText = extractText(file, fileType);

        Resume resume = new Resume();
        resume.setUserId(userId);
        resume.setFileName(fileName);
        resume.setFileType(fileType);
        resume.setRawText(rawText);
        resume.setCreatedAt(LocalDateTime.now());

        resumeRepository.save(resume);
        log.info("简历上传成功: resumeId={}, userId={}, fileType={}", resume.getId(), userId, fileType);

        return resume;
    }

    public Resume parseText(Long userId, String text) {
        Resume resume = new Resume();
        resume.setUserId(userId);
        resume.setFileName("text-input");
        resume.setFileType("txt");
        resume.setRawText(text);
        resume.setCreatedAt(LocalDateTime.now());

        resumeRepository.save(resume);
        log.info("纯文本简历保存成功: resumeId={}, userId={}", resume.getId(), userId);

        return resume;
    }

    public ResumeParsedData parseWithAI(Resume resume) {
        String rawText = resume.getRawText();
        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException("简历内容为空");
        }

        String prompt = buildParsePrompt(rawText);

        try {
            String response = aiService.chat("deepseek-v4-flash", prompt, 2048);

            String jsonContent = extractJson(response);

            ResumeParsedData data = objectMapper.readValue(jsonContent, ResumeParsedData.class);
            resume.setParsed(data);
            resumeRepository.save(resume);

            log.info("简历AI解析成功: resumeId={}", resume.getId());
            return data;

        } catch (Exception e) {
            log.error("简历AI解析失败: resumeId={}, error={}", resume.getId(), e.getMessage());
            throw new RuntimeException("简历解析失败: " + e.getMessage());
        }
    }

    public List<Resume> getUserResumes(Long userId) {
        return resumeRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Resume getResume(String resumeId, Long userId) {
        return resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new IllegalArgumentException("简历不存在"));
    }

    public void deleteResume(String resumeId, Long userId) {
        resumeRepository.deleteByIdAndUserId(resumeId, userId);
        log.info("简历删除成功: resumeId={}, userId={}", resumeId, userId);
    }

    public ResumeParsedData updateParsedData(String resumeId, Long userId, ResumeParsedData data) {
        Resume resume = getResume(resumeId, userId);
        resume.setParsed(data);
        resumeRepository.save(resume);
        log.info("简历解析数据更新成功: resumeId={}", resumeId);
        return data;
    }

    private String detectFileType(String fileName) {
        if (fileName == null) return "txt";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) return "pdf";
        if (lower.endsWith(".docx") || lower.endsWith(".doc")) return "docx";
        return "txt";
    }

    private String extractText(MultipartFile file, String fileType) throws IOException {
        return switch (fileType) {
            case "pdf" -> extractPdfText(file.getInputStream());
            case "docx" -> extractDocxText(file.getInputStream());
            default -> new String(file.getBytes(), StandardCharsets.UTF_8);
        };
    }

    private String extractPdfText(InputStream inputStream) throws IOException {
        try (PDDocument document = Loader.loadPDF(inputStream.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    private String extractDocxText(InputStream inputStream) throws IOException {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph para : document.getParagraphs()) {
                String text = para.getText();
                if (text != null && !text.isBlank()) {
                    sb.append(text).append("\n");
                }
            }
            return sb.toString();
        }
    }

    private String buildParsePrompt(String rawText) {
        return """
            请解析以下简历内容，提取结构化信息。

            【简历内容】
            %s

            【要求】
            返回JSON格式，包含以下字段：
            {
                "summary": "个人简介/自我评价",
                "skills": ["技术栈1", "技术栈2", ...],
                "projects": [
                    {
                        "name": "项目名称",
                        "role": "担任角色",
                        "description": "项目描述",
                        "techStack": ["技术1", "技术2"],
                        "highlights": ["亮点1", "亮点2"]
                    }
                ],
                "workHistory": [
                    {
                        "company": "公司名称",
                        "position": "职位",
                        "duration": "时间段",
                        "description": "工作描述"
                    }
                ],
                "education": "教育背景",
                "yearsOfExperience": 工作年限(数字)
            }

            注意：
            1. 只返回JSON，不要其他内容
            2. 技术栈要具体，如"Java", "Spring Boot", "MySQL"
            3. 项目经历提取最重要的2-3个即可
            4. 如果信息缺失，对应字段填null
            """.formatted(rawText);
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
        return response;
    }
}
