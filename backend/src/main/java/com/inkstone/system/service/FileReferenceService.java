package com.inkstone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.system.domain.FilePurpose;
import com.inkstone.system.domain.StoredFile;
import com.inkstone.system.mapper.StoredFileMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 业务对象引用已上传的文件（api/system.md 第 1 节「业务接口引用文件」）。 */
@Service
public class FileReferenceService {

    private final StoredFileMapper mapper;
    private final Clock clock;

    FileReferenceService(StoredFileMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * 校验文件都存在、由当前账号上传且用途匹配，然后标记为已引用（{@code referenced_at} 只置一次，此后不再被清理，database.md 4.49）。
     * 在保存业务对象的同一事务内调用；张数上限由调用方校验。
     *
     * @param fileIds 请求中的文件 ID，顺序决定 26007 报告哪一个
     * @throws BizException 26007，{@code file_id} 为按请求顺序第一个不满足的文件
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void reference(CurrentUser user, FilePurpose purpose, List<Long> fileIds) {
        if (fileIds.isEmpty()) {
            return;
        }
        // 锁住文件行：校验之后、标记之前不会被清理任务删除
        Map<Long, StoredFile> files = mapper
                .selectList(new LambdaQueryWrapper<StoredFile>()
                        .in(StoredFile::getId, fileIds)
                        .orderByAsc(StoredFile::getId)
                        .last("FOR UPDATE"))
                .stream()
                .collect(Collectors.toMap(StoredFile::getId, Function.identity()));
        for (Long fileId : fileIds) {
            StoredFile file = files.get(fileId);
            if (file == null
                    || file.getPurpose() != purpose
                    || !file.isUploadedBy(user.accountType(), user.accountId())) {
                throw BizException.of(ErrorCode.FILE_REFERENCE_INVALID).with("file_id", fileId);
            }
        }
        LocalDateTime now = LocalDateTime.now(clock);
        mapper.update(new LambdaUpdateWrapper<StoredFile>()
                .set(StoredFile::getReferencedAt, now)
                .set(StoredFile::getUpdatedAt, now)
                .in(StoredFile::getId, fileIds)
                .isNull(StoredFile::getReferencedAt));
    }
}
