package com.inkstone.architecture.fixture.violation.system.service;

import com.inkstone.architecture.fixture.violation.system.media.MediaDecoder;

/** 违规（只引用入口类名）：引用 system.media 中入口以外的类。 */
public class ServiceUsingMediaInternals {

    public String decoderName() {
        return MediaDecoder.class.getName();
    }
}
