/**
 * 上传图片与视频的改写与解析，只在独立子进程中运行（architecture.md ADR-016）。图片 / 视频解析库只允许本包使用；本包不依赖 Spring、mapper 与
 * integration；主进程只引用入口类 {@link com.inkstone.system.media.MediaWorker} 的类名，不调用本包的任何代码。
 */
package com.inkstone.system.media;
