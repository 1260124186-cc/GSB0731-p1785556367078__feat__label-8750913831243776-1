package com.rubber.inventory.service;

import com.rubber.inventory.vo.BackupVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 数据库备份服务接口
 */
public interface BackupService {

    /**
     * 创建数据库备份
     */
    BackupVO createBackup();

    /**
     * 获取备份列表
     */
    List<BackupVO> listBackups();

    /**
     * 恢复数据库
     */
    void restore(String backupName);

    /**
     * 从上传的文件恢复
     */
    void restoreFromFile(MultipartFile file);

    /**
     * 删除备份文件
     */
    void deleteBackup(String backupName);

    /**
     * 下载备份文件
     */
    byte[] downloadBackup(String backupName);
}
