package com.inkstone.system.service;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.dict.DictEnums;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.redis.RateLimiter;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.integration.ExternalServiceException;
import com.inkstone.integration.storage.StoragePort;
import com.inkstone.system.domain.FilePurpose;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.FileUploadRule;
import com.inkstone.system.domain.FileVariant;
import com.inkstone.system.domain.FileVisibility;
import com.inkstone.system.domain.MediaInfo;
import com.inkstone.system.domain.StoredFile;
import com.inkstone.system.dto.FileRef;
import com.inkstone.system.mapper.StoredFileMapper;
import com.inkstone.system.service.ImageProcessor.ProcessedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * API-393 上传文件。校验顺序：用途白名单 → 账号限流 → 大小 → 魔数识别格式 → 像素上限 → 解码读取宽高 / 时长 → 尺寸 / 时长 → 写存储 → 插入
 * {@code sys_file}。
 *
 * <p>格式只取自文件内容，存储名由服务端随机生成；请求中的文件名与 {@code Content-Type} 一律不使用、不保存。任何一步失败都不留下文件。
 */
@Service
public class FileUploadService {

    private static final Logger log = LoggerFactory.getLogger(FileUploadService.class);
    private static final DateTimeFormatter MONTH_DIR = DateTimeFormatter.ofPattern("yyyy/MM/");

    /** 每账号每分钟上传次数（api.md 1.14）：限制单个账号占用解码名额与磁盘的速度。 */
    private static final int BUYER_UPLOADS_PER_MINUTE = 20;

    private static final int MERCHANT_OPS_UPLOADS_PER_MINUTE = 60;
    private static final Duration RATE_WINDOW = Duration.ofMinutes(1);

    private final ImageProcessor imageProcessor;
    private final Mp4Inspector mp4Inspector;
    private final StoragePort storage;
    private final StoredFileMapper mapper;
    private final FileRefService fileRefService;
    private final RateLimiter rateLimiter;
    private final RedisKeys redisKeys;
    private final Clock clock;

    FileUploadService(
            ImageProcessor imageProcessor,
            Mp4Inspector mp4Inspector,
            StoragePort storage,
            StoredFileMapper mapper,
            FileRefService fileRefService,
            RateLimiter rateLimiter,
            RedisKeys redisKeys,
            Clock clock) {
        this.imageProcessor = imageProcessor;
        this.mp4Inspector = mp4Inspector;
        this.storage = storage;
        this.mapper = mapper;
        this.fileRefService = fileRefService;
        this.rateLimiter = rateLimiter;
        this.redisKeys = redisKeys;
        this.clock = clock;
    }

    public FileRef upload(CurrentUser user, String purposeCode, MultipartFile upload) {
        FilePurpose purpose = DictEnums.find(FilePurpose.class, purposeCode)
                .filter(p -> FileUploadRule.of(p).clients().contains(user.accountType()))
                .orElseThrow(() -> BizException.of(ErrorCode.FILE_PURPOSE_UNSUPPORTED));
        checkRate(user);
        FileUploadRule rule = FileUploadRule.of(purpose);
        checkSize(upload.getSize(), rule);

        Path temp = null;
        try {
            FileType type = detectType(upload, rule);
            temp = Files.createTempFile("inkstone-upload-", ".tmp");
            upload.transferTo(temp);
            // 视频没有缩略图
            ProcessedImage image = type == FileType.MP4 ? null : imageProcessor.process(temp, type);
            MediaInfo media = image == null ? mp4Inspector.inspect(temp) : image.media();
            checkMedia(media, rule);
            StoredFile file = newFile(user, purpose, rule.visibility(), type, media);
            save(file, temp, image);
            log.info(
                    "file uploaded: id={}, purpose={}, type={}, bytes={}",
                    file.getId(),
                    purpose,
                    type,
                    file.getSizeBytes());
            return fileRefService.toRef(file, user);
        } catch (IOException | ExternalServiceException e) {
            log.error("file upload failed: purpose={}", purpose, e);
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        } finally {
            deleteTemp(temp);
        }
    }

    /** 通过后无论上传成败都计 1 次。 */
    private void checkRate(CurrentUser user) {
        int limit =
                user.accountType() == OperatorType.BUYER ? BUYER_UPLOADS_PER_MINUTE : MERCHANT_OPS_UPLOADS_PER_MINUTE;
        String client = user.accountType().name().toLowerCase(Locale.ROOT);
        String key = redisKeys.key("rl", "upload", client, String.valueOf(user.accountId()));
        if (!rateLimiter.tryAcquire(key, limit, RATE_WINDOW)) {
            log.warn("file upload rate limit exceeded: {} {}, limit={}/min", client, user.accountId(), limit);
            throw BizException.of(ErrorCode.TOO_MANY_REQUESTS);
        }
    }

    private static void checkSize(long size, FileUploadRule rule) {
        if (size > rule.maxBytes()) {
            throw BizException.of(ErrorCode.FILE_SIZE_EXCEEDED)
                    .with("max_size", rule.maxMb() + "MB")
                    .with("max_mb", rule.maxMb())
                    .with("kind_name", rule.kindName());
        }
    }

    private static FileType detectType(MultipartFile upload, FileUploadRule rule) throws IOException {
        byte[] head;
        try (InputStream in = upload.getInputStream()) {
            head = in.readNBytes(FileType.HEAD_LENGTH);
        }
        return FileType.detect(head).filter(rule.types()::contains).orElseThrow(() -> {
            List<String> allowed =
                    rule.types().stream().map(FileType::extension).toList();
            return BizException.of(ErrorCode.FILE_FORMAT_UNSUPPORTED)
                    .with("allowed", allowed)
                    .with("formats", String.join("、", allowed))
                    .with("kind_name", rule.kindName());
        });
    }

    private static void checkMedia(MediaInfo media, FileUploadRule rule) {
        if (media.durationSec() != null && media.durationSec() > FileUploadRule.MAX_VIDEO_MINUTES * 60) {
            throw BizException.of(ErrorCode.FILE_VIDEO_TOO_LONG)
                    .with("max_minutes", FileUploadRule.MAX_VIDEO_MINUTES)
                    .with("duration_sec", media.durationSec());
        }
        boolean tooSmall = Math.min(media.width(), media.height()) < rule.minSidePx();
        if (tooSmall || (rule.isSquare() && media.width() != media.height())) {
            throw BizException.of(rule.isSquare() ? ErrorCode.FILE_IMAGE_NOT_SQUARE : ErrorCode.FILE_IMAGE_TOO_SMALL)
                    .with("min_px", rule.minSidePx())
                    .with("width", media.width())
                    .with("height", media.height());
        }
    }

    private StoredFile newFile(
            CurrentUser user, FilePurpose purpose, FileVisibility visibility, FileType type, MediaInfo media) {
        LocalDateTime now = LocalDateTime.now(clock);
        String baseKey = (visibility == FileVisibility.PUBLIC ? StoragePort.PUBLIC_PREFIX : StoragePort.PRIVATE_PREFIX)
                + now.format(MONTH_DIR)
                + UUID.randomUUID().toString().replace("-", "");
        StoredFile file = new StoredFile();
        file.setStorageKey(baseKey + "." + type.extension());
        file.setThumbKey(type == FileType.MP4 ? null : baseKey);
        file.setVisibility(visibility);
        file.setPurpose(purpose);
        file.setMimeType(type);
        file.setWidth(media.width());
        file.setHeight(media.height());
        file.setDurationSec(media.durationSec());
        file.setUploaderType(user.accountType());
        file.setUploaderId(user.accountId());
        file.setCreatedAt(now);
        file.setUpdatedAt(now);
        return file;
    }

    /** 写入原图与缩略图并插入记录；任何一步失败都删除已写入的全部文件。 */
    private void save(StoredFile file, Path content, ProcessedImage image) throws IOException {
        List<String> writtenKeys = new ArrayList<>();
        try {
            MessageDigest sha256 = sha256();
            try (InputStream in = new DigestInputStream(Files.newInputStream(content), sha256)) {
                put(file.getStorageKey(), in, writtenKeys);
            }
            file.setSizeBytes(Files.size(content));
            file.setSha256(HexFormat.of().formatHex(sha256.digest()));
            if (image != null) {
                put(file.keyOf(FileVariant.THUMB_800), new ByteArrayInputStream(image.largeThumbnail()), writtenKeys);
                put(file.keyOf(FileVariant.THUMB_400), new ByteArrayInputStream(image.smallThumbnail()), writtenKeys);
            }
            mapper.insert(file);
        } catch (IOException | RuntimeException e) {
            writtenKeys.forEach(key -> deleteStored(key, e));
            throw e;
        }
    }

    private void put(String key, InputStream content, List<String> writtenKeys) {
        storage.put(key, content);
        writtenKeys.add(key);
    }

    private void deleteStored(String key, Exception cause) {
        try {
            storage.delete(key);
        } catch (ExternalServiceException e) {
            cause.addSuppressed(e);
        }
    }

    private static void deleteTemp(Path temp) {
        if (temp == null) {
            return;
        }
        try {
            Files.deleteIfExists(temp);
        } catch (IOException e) {
            log.warn("temp upload file not deleted: {}", temp, e);
        }
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
