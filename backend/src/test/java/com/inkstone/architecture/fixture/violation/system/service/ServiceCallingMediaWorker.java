package com.inkstone.architecture.fixture.violation.system.service;

import com.inkstone.architecture.fixture.violation.system.media.MediaWorker;

/** 违规（只引用入口类名）：在主进程内直接调用子进程入口。 */
public class ServiceCallingMediaWorker {

    public void process(String workDir) {
        MediaWorker.main(new String[] {workDir});
    }
}
