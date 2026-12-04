package com.inkstone;

import com.inkstone.common.time.BeijingTime;
import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class InkstoneApplication {

    public static void main(String[] args) {
        useBeijingAsDefaultTimeZone();
        SpringApplication.run(InkstoneApplication.class, args);
    }

    /**
     * NFR-018 全栈北京时间：业务时钟、Jackson、JDBC、日志已显式指定时区，这里再固定 JVM 默认时区，
     * 使隐式依赖默认时区的代码（如未写 zone 的 cron、第三方库格式化）在任何开发机上都按北京时间运行。
     */
    static void useBeijingAsDefaultTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone(BeijingTime.ZONE));
    }
}
