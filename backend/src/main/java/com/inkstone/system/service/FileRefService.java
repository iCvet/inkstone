package com.inkstone.system.service;

import com.inkstone.common.security.CurrentUser;
import com.inkstone.integration.storage.StoragePort;
import com.inkstone.system.domain.FileVariant;
import com.inkstone.system.domain.FileVisibility;
import com.inkstone.system.domain.StoredFile;
import com.inkstone.system.dto.FileRef;
import com.inkstone.system.mapper.StoredFileMapper;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** 组装文件对象 {@link FileRef}（api/system.md 4.1），供返回图片、视频、凭证、资质的接口使用。 */
@Service
public class FileRefService {

    private final StoredFileMapper mapper;
    private final StoragePort storage;
    private final FileUrlSigner signer;

    FileRefService(StoredFileMapper mapper, StoragePort storage, FileUrlSigner signer) {
        this.mapper = mapper;
        this.storage = storage;
        this.signer = signer;
    }

    /**
     * 按 ID 批量取文件对象；不存在的 ID 不在结果中。
     *
     * <p>私有文件的地址带有只对 {@code viewer} 有效的签名，等于授权其下载：调用方必须先完成业务归属校验（API-394）。
     */
    public Map<Long, FileRef> findAll(Collection<Long> fileIds, CurrentUser viewer) {
        if (fileIds.isEmpty()) {
            return Map.of();
        }
        return mapper.selectByIds(fileIds).stream()
                .collect(Collectors.toMap(StoredFile::getId, file -> toRef(file, viewer)));
    }

    FileRef toRef(StoredFile file, CurrentUser viewer) {
        return new FileRef(
                file.getId(),
                file.getPurpose(),
                file.getVisibility(),
                url(file, FileVariant.ORIGINAL, viewer),
                url(file, FileVariant.THUMB_800, viewer),
                url(file, FileVariant.THUMB_400, viewer),
                file.getMimeType().mimeType(),
                file.getSizeBytes(),
                file.getWidth(),
                file.getHeight(),
                file.getDurationSec());
    }

    private String url(StoredFile file, FileVariant variant, CurrentUser viewer) {
        String key = file.keyOf(variant);
        if (key == null) {
            return null;
        }
        if (file.getVisibility() == FileVisibility.PUBLIC) {
            return storage.publicUrl(key);
        }
        String client = viewer.accountType().name().toLowerCase(Locale.ROOT);
        String url = "/api/v1/" + client + "/files/" + file.getId() + "/content?"
                + signer.sign(file.getId(), viewer.accountType(), viewer.accountId());
        return variant == FileVariant.ORIGINAL ? url : url + "&variant=" + variant.code();
    }
}
