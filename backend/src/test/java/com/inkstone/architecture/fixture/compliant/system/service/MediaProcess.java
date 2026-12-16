package com.inkstone.architecture.fixture.compliant.system.service;

import com.inkstone.architecture.fixture.compliant.system.media.MediaWorker;

/** 合规：system.service 只引用子进程入口的类名。 */
public class MediaProcess {

    public String entryPoint() {
        return MediaWorker.class.getName();
    }
}
