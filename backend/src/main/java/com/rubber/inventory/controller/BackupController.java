package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.service.BackupService;
import com.rubber.inventory.vo.BackupVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 数据库备份控制器
 */
@RestController
@RequestMapping("/backup")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class BackupController {

    private final BackupService backupService;

    /**
     * 获取备份列表
     */
    @GetMapping
    public Result<List<BackupVO>> list() {
        return Result.success(backupService.listBackups());
    }

    /**
     * 创建备份
     */
    @PostMapping
    @OperationLog(module = "数据备份", operation = "创建备份")
    public Result<BackupVO> create() {
        return Result.success(backupService.createBackup());
    }

    /**
     * 恢复备份
     */
    @PostMapping("/restore/{backupName}")
    @OperationLog(module = "数据备份", operation = "恢复备份")
    public Result<Void> restore(@PathVariable String backupName) {
        backupService.restore(backupName);
        return Result.success();
    }

    /**
     * 上传备份文件并恢复
     */
    @PostMapping("/restore/upload")
    @OperationLog(module = "数据备份", operation = "上传恢复")
    public Result<Void> restoreFromFile(@RequestParam("file") MultipartFile file) {
        backupService.restoreFromFile(file);
        return Result.success();
    }

    /**
     * 下载备份文件
     */
    @GetMapping("/download/{backupName}")
    public void download(@PathVariable String backupName, HttpServletResponse response) throws IOException {
        byte[] data = backupService.downloadBackup(backupName);
        
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, 
                "attachment;filename=" + URLEncoder.encode(backupName, StandardCharsets.UTF_8));
        response.setContentLength(data.length);
        response.getOutputStream().write(data);
    }

    /**
     * 删除备份
     */
    @DeleteMapping("/{backupName}")
    @OperationLog(module = "数据备份", operation = "删除备份")
    public Result<Void> delete(@PathVariable String backupName) {
        backupService.deleteBackup(backupName);
        return Result.success();
    }
}
