package com.inkstone.architecture.fixture.violation.system.service;

import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** 违规（解析库限于 system.media）：主进程用 ImageIO 打开上传内容。 */
public class ServiceUsingImageIo {

    public int width(File upload) throws IOException {
        return ImageIO.read(upload).getWidth();
    }
}
