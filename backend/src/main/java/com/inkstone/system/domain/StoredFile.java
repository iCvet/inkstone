package com.inkstone.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.inkstone.common.audit.OperatorType;
import java.time.LocalDateTime;

/** 上传文件的元数据（database.md 4.49 {@code sys_file}）；不叫 {@code File}，避免与 {@link java.io.File} 混淆。 */
@TableName("sys_file")
public class StoredFile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String storageKey;
    private FileVisibility visibility;
    private FilePurpose purpose;
    private FileType mimeType;
    private Long sizeBytes;
    private Integer width;
    private Integer height;
    private Integer durationSec;
    private String sha256;
    private String thumbKey;
    private OperatorType uploaderType;
    private Long uploaderId;
    private LocalDateTime referencedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 是否由该账号上传。 */
    public boolean isUploadedBy(OperatorType accountType, long accountId) {
        return uploaderType == accountType && uploaderId == accountId;
    }

    /** 该规格的存储键；文件没有缩略图（视频）时缩略图规格为 null。 */
    public String keyOf(FileVariant variant) {
        if (variant == FileVariant.ORIGINAL) {
            return storageKey;
        }
        if (thumbKey == null) {
            return null;
        }
        return thumbKey + (variant == FileVariant.THUMB_800 ? "_800.webp" : "_400.webp");
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public void setStorageKey(String storageKey) {
        this.storageKey = storageKey;
    }

    public FileVisibility getVisibility() {
        return visibility;
    }

    public void setVisibility(FileVisibility visibility) {
        this.visibility = visibility;
    }

    public FilePurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(FilePurpose purpose) {
        this.purpose = purpose;
    }

    public FileType getMimeType() {
        return mimeType;
    }

    public void setMimeType(FileType mimeType) {
        this.mimeType = mimeType;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public Integer getWidth() {
        return width;
    }

    public void setWidth(Integer width) {
        this.width = width;
    }

    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
    }

    public Integer getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(Integer durationSec) {
        this.durationSec = durationSec;
    }

    public String getSha256() {
        return sha256;
    }

    public void setSha256(String sha256) {
        this.sha256 = sha256;
    }

    public String getThumbKey() {
        return thumbKey;
    }

    public void setThumbKey(String thumbKey) {
        this.thumbKey = thumbKey;
    }

    public OperatorType getUploaderType() {
        return uploaderType;
    }

    public void setUploaderType(OperatorType uploaderType) {
        this.uploaderType = uploaderType;
    }

    public Long getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Long uploaderId) {
        this.uploaderId = uploaderId;
    }

    public LocalDateTime getReferencedAt() {
        return referencedAt;
    }

    public void setReferencedAt(LocalDateTime referencedAt) {
        this.referencedAt = referencedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
