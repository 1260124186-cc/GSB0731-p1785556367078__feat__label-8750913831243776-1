package com.rubber.inventory.service.impl;

import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.service.BackupService;
import com.rubber.inventory.vo.BackupVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * 数据库备份服务实现
 */
@Slf4j
@Service
public class BackupServiceImpl implements BackupService {

    @Value("${spring.datasource.url}")
    private String dbUrl;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    @Value("${backup.path:./backups}")
    private String backupPath;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    @Override
    public BackupVO createBackup() {
        try {
            // 确保备份目录存在
            Path backupDir = Paths.get(backupPath);
            if (!Files.exists(backupDir)) {
                Files.createDirectories(backupDir);
            }

            // 解析数据库名
            String dbName = extractDbName(dbUrl);
            String host = extractHost(dbUrl);
            String port = extractPort(dbUrl);

            // 生成备份文件名
            String fileName = "backup_" + dbName + "_" + LocalDateTime.now().format(DATE_FORMAT) + ".sql";
            Path backupFile = backupDir.resolve(fileName);

            // 执行mysqldump命令
            String[] command = {
                    "mysqldump",
                    "-h" + host,
                    "-P" + port,
                    "-u" + dbUsername,
                    "-p" + dbPassword,
                    "--default-character-set=utf8mb4",
                    "--single-transaction",
                    "--routines",
                    "--triggers",
                    dbName
            };

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectOutput(backupFile.toFile());
            pb.redirectErrorStream(false);

            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                // 读取错误信息
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                    String errorMsg = reader.lines().reduce("", (a, b) -> a + b);
                    log.error("备份失败: {}", errorMsg);
                    throw new BusinessException("备份失败: " + errorMsg);
                }
            }

            // 返回备份信息
            BackupVO vo = new BackupVO();
            vo.setFileName(fileName);
            vo.setFileSize(Files.size(backupFile));
            vo.setFileSizeFormat(formatFileSize(Files.size(backupFile)));
            vo.setBackupTime(LocalDateTime.now());

            log.info("数据库备份成功: {}", fileName);
            return vo;
        } catch (IOException | InterruptedException e) {
            log.error("备份失败", e);
            throw new BusinessException("备份失败: " + e.getMessage());
        }
    }

    @Override
    public List<BackupVO> listBackups() {
        List<BackupVO> backups = new ArrayList<>();
        Path backupDir = Paths.get(backupPath);

        if (!Files.exists(backupDir)) {
            return backups;
        }

        try (Stream<Path> files = Files.list(backupDir)) {
            files.filter(p -> p.toString().endsWith(".sql"))
                    .sorted(Comparator.comparing(p -> {
                        try {
                            return Files.getLastModifiedTime((Path) p);
                        } catch (IOException e) {
                            return null;
                        }
                    }).reversed())
                    .forEach(p -> {
                        try {
                            BackupVO vo = new BackupVO();
                            vo.setFileName(p.getFileName().toString());
                            vo.setFileSize(Files.size(p));
                            vo.setFileSizeFormat(formatFileSize(Files.size(p)));
                            vo.setBackupTime(LocalDateTime.ofInstant(
                                    Files.getLastModifiedTime(p).toInstant(),
                                    ZoneId.systemDefault()));
                            backups.add(vo);
                        } catch (IOException e) {
                            log.error("读取备份文件信息失败", e);
                        }
                    });
        } catch (IOException e) {
            log.error("读取备份目录失败", e);
        }

        return backups;
    }

    @Override
    public void restore(String backupName) {
        Path backupFile = Paths.get(backupPath, backupName);
        if (!Files.exists(backupFile)) {
            throw new BusinessException("备份文件不存在");
        }

        doRestore(backupFile);
    }

    @Override
    public void restoreFromFile(MultipartFile file) {
        try {
            // 保存上传的文件到临时目录
            Path tempFile = Files.createTempFile("restore_", ".sql");
            file.transferTo(tempFile.toFile());

            doRestore(tempFile);

            // 删除临时文件
            Files.deleteIfExists(tempFile);
        } catch (IOException e) {
            log.error("恢复失败", e);
            throw new BusinessException("恢复失败: " + e.getMessage());
        }
    }

    private void doRestore(Path backupFile) {
        try {
            String dbName = extractDbName(dbUrl);
            String host = extractHost(dbUrl);
            String port = extractPort(dbUrl);

            String[] command = {
                    "mysql",
                    "-h" + host,
                    "-P" + port,
                    "-u" + dbUsername,
                    "-p" + dbPassword,
                    "--default-character-set=utf8mb4",
                    dbName
            };

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectInput(backupFile.toFile());

            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                    String errorMsg = reader.lines().reduce("", (a, b) -> a + b);
                    log.error("恢复失败: {}", errorMsg);
                    throw new BusinessException("恢复失败: " + errorMsg);
                }
            }

            log.info("数据库恢复成功: {}", backupFile.getFileName());
        } catch (IOException | InterruptedException e) {
            log.error("恢复失败", e);
            throw new BusinessException("恢复失败: " + e.getMessage());
        }
    }

    @Override
    public void deleteBackup(String backupName) {
        try {
            Path backupFile = Paths.get(backupPath, backupName);
            if (Files.exists(backupFile)) {
                Files.delete(backupFile);
                log.info("删除备份文件: {}", backupName);
            }
        } catch (IOException e) {
            log.error("删除备份失败", e);
            throw new BusinessException("删除备份失败");
        }
    }

    @Override
    public byte[] downloadBackup(String backupName) {
        try {
            Path backupFile = Paths.get(backupPath, backupName);
            if (!Files.exists(backupFile)) {
                throw new BusinessException("备份文件不存在");
            }
            return Files.readAllBytes(backupFile);
        } catch (IOException e) {
            log.error("下载备份失败", e);
            throw new BusinessException("下载备份失败");
        }
    }

    // ============== 工具方法 ==============

    private String extractDbName(String url) {
        // jdbc:mysql://host:port/dbname?params
        // 先移除查询参数，避免参数中的 / 影响解析（如 Asia/Shanghai）
        int queryIdx = url.indexOf("?");
        String urlWithoutParams = queryIdx > 0 ? url.substring(0, queryIdx) : url;
        // 从最后一个 / 后提取数据库名
        return urlWithoutParams.substring(urlWithoutParams.lastIndexOf("/") + 1);
    }

    private String extractHost(String url) {
        // jdbc:mysql://host:port/dbname
        String temp = url.substring(url.indexOf("//") + 2);
        int idx = temp.indexOf(":");
        return idx > 0 ? temp.substring(0, idx) : temp.substring(0, temp.indexOf("/"));
    }

    private String extractPort(String url) {
        String temp = url.substring(url.indexOf("//") + 2);
        int startIdx = temp.indexOf(":");
        if (startIdx < 0) return "3306";
        int endIdx = temp.indexOf("/");
        return temp.substring(startIdx + 1, endIdx);
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else if (bytes < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
        }
    }
}
