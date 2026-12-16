package com.inkstone.architecture.fixture.compliant.system.media;

import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** 合规：子进程入口使用图片解析库。 */
public final class MediaWorker {

    private MediaWorker() {}

    public static void main(String[] args) throws IOException {
        ImageIO.read(new File(args[0]));
    }
}
