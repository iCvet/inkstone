package com.inkstone.integration.storage;

import com.inkstone.integration.ExternalServiceException;
import java.io.InputStream;

/**
 * 文件存储端口（architecture.md 3.4，NFR-010）；适配器由 {@code inkstone.storage.provider} 选择。
 *
 * <p>存储键（{@code sys_file.storage_key}）以 {@link #PUBLIC_PREFIX} 或 {@link #PRIVATE_PREFIX} 开头，其后为 {@code /} 分隔的路径段，
 * 每段以字母或数字开头、只含字母、数字与 {@code . _ -}。键由服务端生成，不得含用户输入；不合规的键一律视为调用失败。全部方法在事务之外调用。
 */
public interface StoragePort {

    /** 公开文件的键前缀。 */
    String PUBLIC_PREFIX = "public/";

    /** 私有文件的键前缀。 */
    String PRIVATE_PREFIX = "private/";

    /**
     * 流式写入一个新文件，不覆盖已有文件；失败时不留下残余内容。不关闭 {@code content}。
     *
     * @throws ExternalServiceException 写入失败（含读取 {@code content} 失败、键已存在）
     */
    void put(String key, InputStream content);

    /**
     * 打开文件内容，由调用方关闭。
     *
     * @throws ExternalServiceException 文件不存在或无法读取
     */
    InputStream openStream(String key);

    /**
     * 删除文件；不存在时不做任何事。
     *
     * @throws ExternalServiceException 删除失败
     */
    void delete(String key);

    /**
     * 公开文件的访问地址。
     *
     * @throws IllegalArgumentException 不是公开文件的键
     */
    String publicUrl(String key);
}
