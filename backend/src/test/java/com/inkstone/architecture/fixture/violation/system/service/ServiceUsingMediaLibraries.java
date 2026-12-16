package com.inkstone.architecture.fixture.violation.system.service;

import com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi;
import net.coobird.thumbnailator.Thumbnailator;
import org.mp4parser.IsoFile;

/** 违规（解析库限于 system.media）：主进程使用第三方解析库。 */
public class ServiceUsingMediaLibraries {

    public Object[] parsers() {
        return new Object[] {WebPImageReaderSpi.class, Thumbnailator.class, IsoFile.class};
    }
}
