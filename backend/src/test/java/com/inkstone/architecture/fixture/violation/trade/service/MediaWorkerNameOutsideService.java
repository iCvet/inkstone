package com.inkstone.architecture.fixture.violation.trade.service;

import com.inkstone.architecture.fixture.violation.system.media.MediaWorker;

/** 违规（只引用入口类名）：system.service 以外的代码启动子进程。 */
public class MediaWorkerNameOutsideService {

    public String entryPoint() {
        return MediaWorker.class.getName();
    }
}
