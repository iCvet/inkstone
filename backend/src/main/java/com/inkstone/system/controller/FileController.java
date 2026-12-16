package com.inkstone.system.controller;

import com.inkstone.common.dict.DictEnums;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.system.domain.FileVariant;
import com.inkstone.system.dto.FileRef;
import com.inkstone.system.service.FileContent;
import com.inkstone.system.service.FileDownloadService;
import com.inkstone.system.service.FileUploadService;
import io.swagger.v3.oas.annotations.Parameter;
import java.time.Duration;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传与私有文件下载：API-393、API-394。三端同一契约，端与账号取自 {@link CurrentUser}（各端会话拦截器只放行本端账号），因此不按端拆成
 * 三个控制器。
 */
@RestController
@RequestMapping({"/api/v1/buyer/files", "/api/v1/merchant/files", "/api/v1/ops/files"})
public class FileController {

    private static final CacheControl CACHE_CONTROL =
            CacheControl.maxAge(Duration.ofHours(1)).cachePrivate();

    private final FileUploadService fileUploadService;
    private final FileDownloadService fileDownloadService;

    public FileController(FileUploadService fileUploadService, FileDownloadService fileDownloadService) {
        this.fileUploadService = fileUploadService;
        this.fileDownloadService = fileDownloadService;
    }

    /**
     * API-393 上传文件：一个请求一个文件。
     *
     * @param user 须显式隐藏：multipart 请求中，springdoc 把它当作请求体，先于 SecurityConfig 的统一隐藏
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileRef upload(
            @Parameter(hidden = true) CurrentUser user,
            @RequestParam("file") MultipartFile file,
            @RequestParam("purpose") String purpose) {
        return fileUploadService.upload(user, purpose, file);
    }

    /** API-394 下载私有文件。 */
    @GetMapping("/{file_id}/content")
    public ResponseEntity<Resource> download(
            CurrentUser user,
            @PathVariable("file_id") long fileId,
            @RequestParam(name = "exp", required = false) Long exp,
            @RequestParam(name = "sig", required = false) String sig,
            @RequestParam(name = "variant", defaultValue = "ORIGINAL") String variant) {
        FileContent content = fileDownloadService.open(
                user, fileId, DictEnums.fromCode(FileVariant.class, variant, "variant"), exp, sig);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mimeType()))
                .cacheControl(CACHE_CONTROL)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(content.stream()));
    }
}
