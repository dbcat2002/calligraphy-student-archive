package com.calligraphy.modules.student.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.dto.StudentExcelRow;
import com.calligraphy.modules.student.dto.StudentImportDTO;
import com.calligraphy.modules.student.entity.StuImportError;
import com.calligraphy.modules.student.service.StuImportBatchService;
import com.calligraphy.modules.student.vo.ImportBatchVO;
import com.calligraphy.modules.student.vo.ImportErrorVO;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/student-import")
@RequiredArgsConstructor
public class StuImportBatchController {

    private final StuImportBatchService importBatchService;

    @Value("${app.upload.dir:#{systemProperties['java.io.tmpdir']}}")
    private String uploadDir;

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String fileName = URLEncoder.encode("学员导入模板.xlsx", StandardCharsets.UTF_8);
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName);

        // Write template with example row
        StudentExcelRow example = new StudentExcelRow();
        example.setName("张阿姨");
        example.setWechatNickname("春暖花开");
        example.setPhone("13888889999");
        example.setCity("北京");
        example.setAgeRange("56-60");
        example.setSourceChannel("抖音直播");
        example.setTrainingCampPeriod("2026年6月第1期");
        example.setOwnerAccount("teacher_a");
        example.setTags("直播下粉;强意向");

        EasyExcel.write(response.getOutputStream(), StudentExcelRow.class)
                .sheet("学员数据")
                .doWrite(List.of(example));
    }

    @PostMapping("/upload")
    @RequiresPerm("student:create")
    @OperationLog(action = "import_start", target = "student")
    public R<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "defaultStage", defaultValue = "training_camp") String defaultStage,
            @RequestParam(value = "defaultTeamId", required = false) Long defaultTeamId,
            @RequestParam(value = "defaultOwnerId", required = false) Long defaultOwnerId,
            @RequestParam(value = "defaultSupervisorId", required = false) Long defaultSupervisorId,
            @RequestParam(value = "defaultPeriod", required = false) String defaultPeriod,
            @RequestParam(value = "defaultSourceChannel", required = false) String defaultSourceChannel,
            @RequestParam(value = "duplicateStrategy", defaultValue = "update") String duplicateStrategy
    ) throws IOException {
        if (file.isEmpty()) {
            return R.fail("请选择文件");
        }

        String originalName = file.getOriginalFilename();
        String ext = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf("."))
                : ".xlsx";
        String savedName = "import_" + StpUtil.getLoginIdAsLong() + "_"
                + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "_" + System.currentTimeMillis() + ext;

        Path dir = Paths.get(uploadDir);
        if (!Files.exists(dir)) Files.createDirectories(dir);
        Path filePath = dir.resolve(savedName);
        file.transferTo(filePath.toFile());

        StudentImportDTO dto = new StudentImportDTO();
        dto.setDefaultStage(defaultStage);
        dto.setDefaultTeamId(defaultTeamId);
        dto.setDefaultOwnerId(defaultOwnerId);
        dto.setDefaultSupervisorId(defaultSupervisorId);
        dto.setDefaultPeriod(defaultPeriod);
        dto.setDefaultSourceChannel(defaultSourceChannel);
        dto.setDuplicateStrategy(duplicateStrategy);

        Long batchId = importBatchService.createBatch(dto, originalName, filePath.toString());

        // Trigger async parsing
        importBatchService.asyncParse(batchId);

        Map<String, Object> result = new HashMap<>();
        result.put("batchId", batchId);
        return R.ok(result);
    }

    @GetMapping("/batch/{batchId}")
    @RequiresPerm("student:view")
    public R<ImportBatchVO> getBatchDetail(@PathVariable Long batchId) {
        return R.ok(importBatchService.getBatchDetail(batchId));
    }

    @GetMapping("/batch/list")
    @RequiresPerm("student:view")
    public R<IPage<ImportBatchVO>> batchList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return R.ok(importBatchService.pageList(pageNum, pageSize));
    }

    @GetMapping("/batch/{batchId}/errors")
    @RequiresPerm("student:view")
    public R<IPage<ImportErrorVO>> errorList(
            @PathVariable Long batchId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return R.ok(importBatchService.getErrorList(batchId, pageNum, pageSize));
    }

    @GetMapping("/batch/{batchId}/errors/export")
    @RequiresPerm("student:view")
    @OperationLog(action = "export", target = "student_import")
    public void exportErrors(@PathVariable Long batchId, HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String fileName = URLEncoder.encode("导入错误明细.xlsx", StandardCharsets.UTF_8);
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName);

        List<StuImportError> errors = importBatchService.getAllErrors(batchId);
        List<List<String>> data = errors.stream().map(e -> List.of(
                String.valueOf(e.getRowNumber()),
                e.getErrorType(),
                e.getRawData(),
                e.getErrorMessage()
        )).collect(Collectors.toList());

        List<List<String>> headers = List.of(
                List.of("Excel行号"), List.of("错误类型"), List.of("原始数据"), List.of("错误说明"));

        EasyExcel.write(response.getOutputStream())
                .head(headers)
                .sheet("错误明细")
                .doWrite(data);
    }
}
