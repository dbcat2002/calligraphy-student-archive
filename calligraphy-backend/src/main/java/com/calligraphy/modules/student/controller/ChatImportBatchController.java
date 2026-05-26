package com.calligraphy.modules.student.controller;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.dto.ChatExcelRow;
import com.calligraphy.modules.student.service.ChatImportBatchService;
import com.calligraphy.modules.student.vo.ChatImportBatchVO;
import com.calligraphy.modules.student.vo.ChatImportErrorVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatImportBatchController {

    private final ChatImportBatchService importBatchService;

    @Value("${app.upload.dir:#{systemProperties['java.io.tmpdir']}}")
    private String uploadDir;

    @GetMapping("/template")
    @RequiresPerm("chat:download_template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String fileName = URLEncoder.encode("聊天记录导入模板.xlsx", StandardCharsets.UTF_8);
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName);

        ChatExcelRow example = new ChatExcelRow();
        example.setStudentPhone("13888889999");
        example.setExternalCustomerId("wmABC123");
        example.setStudentName("张阿姨");
        example.setStudentWechatNickname("春暖花开");
        example.setEmployeeName("王老师");
        example.setEmployeeAccount("teacher_b");
        example.setSenderType("student");
        example.setSenderName("张阿姨");
        example.setMessageTime("2026-05-09 10:23:00");
        example.setMessageType("text");
        example.setTextContent("王老师好，我刚加入陪伴营，请多关照～");
        example.setConversationId("conv_001");
        example.setRemark("");

        EasyExcel.write(response.getOutputStream(), ChatExcelRow.class)
            .sheet("聊天记录")
            .doWrite(java.util.Collections.singletonList(example));
    }

    @PostMapping("/import/upload")
    @RequiresPerm("chat:import")
    @OperationLog(action = "import_start", target = "chat")
    public R<Long> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return R.fail("文件不能为空");
        }

        String originalName = file.getOriginalFilename();
        Path dir = Paths.get(uploadDir);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        String savedName = System.currentTimeMillis() + "_" + originalName;
        Path filePath = dir.resolve(savedName);
        file.transferTo(filePath.toFile());

        Long batchId = importBatchService.createBatch(originalName, filePath.toString());

        // Trigger async parsing
        importBatchService.asyncParse(batchId, filePath.toString());

        return R.ok(batchId);
    }

    @GetMapping("/import/batch/{batchId}")
    @RequiresPerm("chat:import")
    public R<ChatImportBatchVO> getBatch(@PathVariable Long batchId) {
        return R.ok(importBatchService.getBatchDetail(batchId));
    }

    @GetMapping("/import/batch/list")
    @RequiresPerm("chat:import")
    public R<IPage<ChatImportBatchVO>> batchList(
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "1") Integer pageNum,
        @RequestParam(defaultValue = "10") Integer pageSize) {
        return R.ok(importBatchService.pageList(status, pageNum, pageSize));
    }

    @GetMapping("/import/batch/{batchId}/errors")
    @RequiresPerm("chat:import")
    public R<IPage<ChatImportErrorVO>> errors(
        @PathVariable Long batchId,
        @RequestParam(defaultValue = "1") Integer pageNum,
        @RequestParam(defaultValue = "20") Integer pageSize) {
        return R.ok(importBatchService.getErrorList(batchId, pageNum, pageSize));
    }
}
