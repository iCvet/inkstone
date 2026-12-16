package com.inkstone.system.service;

import java.io.InputStream;

/**
 * 可下载的文件内容；{@code stream} 由使用方关闭。
 *
 * @param mimeType 只可能是 {@link com.inkstone.system.domain.FileType} 中的取值
 */
public record FileContent(InputStream stream, String mimeType) {}
