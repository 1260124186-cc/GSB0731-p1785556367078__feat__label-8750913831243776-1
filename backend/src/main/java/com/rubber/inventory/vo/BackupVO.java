package com.rubber.inventory.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 备份信息VO
 */
@Data
public class BackupVO {

    /**
     * 备份文件名
     */
    private String fileName;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件大小（格式化）
     */
    private String fileSizeFormat;

    /**
     * 备份时间
     */
    private LocalDateTime backupTime;
}
