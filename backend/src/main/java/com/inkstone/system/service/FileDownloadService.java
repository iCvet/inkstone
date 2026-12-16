package com.inkstone.system.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.integration.ExternalServiceException;
import com.inkstone.integration.storage.StoragePort;
import com.inkstone.system.domain.FilePurpose;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.FileVariant;
import com.inkstone.system.domain.FileVisibility;
import com.inkstone.system.domain.StoredFile;
import com.inkstone.system.mapper.StoredFileMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** API-394 下载私有文件：上传者本人，或持有签给当前会话账号的有效签名；其余情况一律 26404，与文件不存在相同（NFR-007）。 */
@Service
public class FileDownloadService {

    private static final Logger log = LoggerFactory.getLogger(FileDownloadService.class);

    private final StoredFileMapper mapper;
    private final StoragePort storage;
    private final FileUrlSigner signer;

    FileDownloadService(StoredFileMapper mapper, StoragePort storage, FileUrlSigner signer) {
        this.mapper = mapper;
        this.storage = storage;
        this.signer = signer;
    }

    /**
     * @param exp 签名过期时刻（unix 秒），上传者本人可不传
     * @param sig 签名，同上
     */
    public FileContent open(CurrentUser user, long fileId, FileVariant variant, Long exp, String sig) {
        StoredFile file = mapper.selectById(fileId);
        if (file == null || file.getVisibility() != FileVisibility.PRIVATE) {
            throw BizException.of(ErrorCode.FILE_NOT_FOUND);
        }
        if (!file.isUploadedBy(user.accountType(), user.accountId()) && !isSigned(file, user, exp, sig)) {
            log.warn("private file access denied: file={}, client={}", fileId, user.accountType());
            throw BizException.of(ErrorCode.FILE_NOT_FOUND);
        }
        String key = file.keyOf(variant);
        if (key == null) {
            throw BizException.of(ErrorCode.FILE_NOT_FOUND);
        }
        try {
            FileType type = variant == FileVariant.ORIGINAL ? file.getMimeType() : FileType.JPEG;
            return new FileContent(storage.openStream(key), type.mimeType());
        } catch (ExternalServiceException e) {
            log.error("stored file unreadable: file={}", fileId, e);
            throw BizException.of(ErrorCode.FILE_NOT_FOUND);
        }
    }

    /** 客服图片的会话对方经客服接口查看（cs.md API-177 / 187），这里只认上传者。 */
    private boolean isSigned(StoredFile file, CurrentUser user, Long exp, String sig) {
        return file.getPurpose() != FilePurpose.CS_IMAGE
                && signer.verify(file.getId(), user.accountType(), user.accountId(), exp, sig);
    }
}
