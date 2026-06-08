package com.aiassistant.interview.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.aiassistant.common.ApiResponse;
import com.aiassistant.interview.model.Resume;
import com.aiassistant.interview.model.ResumeParsedData;
import com.aiassistant.interview.service.ResumeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Tag(name = "简历管理", description = "简历上传、解析、管理")
@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @Operation(summary = "上传简历")
    @PostMapping
    public ApiResponse<Resume> uploadResume(
            @RequestParam("file") MultipartFile file) throws IOException {
        long userId = StpUtil.getLoginIdAsLong();
        Resume resume = resumeService.upload(userId, file);
        return ApiResponse.success(resume);
    }

    @Operation(summary = "提交纯文本简历")
    @PostMapping("/parse")
    public ApiResponse<Resume> parseText(
            @Valid @RequestBody TextResumeRequest request) {
        long userId = StpUtil.getLoginIdAsLong();
        Resume resume = resumeService.parseText(userId, request.getText());
        return ApiResponse.success(resume);
    }

    @Operation(summary = "获取简历列表")
    @GetMapping
    public ApiResponse<List<Resume>> getResumes() {
        long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(resumeService.getUserResumes(userId));
    }

    @Operation(summary = "获取简历详情")
    @GetMapping("/{resumeId}")
    public ApiResponse<Resume> getResume(@PathVariable String resumeId) {
        long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(resumeService.getResume(resumeId, userId));
    }

    @Operation(summary = "AI解析简历")
    @PostMapping("/{resumeId}/parse")
    public ApiResponse<ResumeParsedData> parseResume(@PathVariable String resumeId) {
        long userId = StpUtil.getLoginIdAsLong();
        Resume resume = resumeService.getResume(resumeId, userId);
        return ApiResponse.success(resumeService.parseWithAI(resume));
    }

    @Operation(summary = "确认/修正简历解析结果")
    @PutMapping("/{resumeId}/parsed")
    public ApiResponse<ResumeParsedData> updateParsedData(
            @PathVariable String resumeId,
            @Valid @RequestBody ResumeParsedData data) {
        long userId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(resumeService.updateParsedData(resumeId, userId, data));
    }

    @Operation(summary = "删除简历")
    @DeleteMapping("/{resumeId}")
    public ApiResponse<Void> deleteResume(@PathVariable String resumeId) {
        long userId = StpUtil.getLoginIdAsLong();
        resumeService.deleteResume(resumeId, userId);
        return ApiResponse.success(null);
    }

    @Data
    public static class TextResumeRequest {
        @NotBlank(message = "简历内容不能为空")
        private String text;
    }
}
