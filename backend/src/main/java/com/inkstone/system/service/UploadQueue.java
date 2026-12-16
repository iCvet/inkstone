package com.inkstone.system.service;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.security.CurrentUser;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 上传内容的处理顺序（api/system.md 4.4「处理资源」）：全局一次处理一个、先到先得；同一账号的上传依次处理，前一个处理完，下一个才进入全局
 * 排队，因此一个账号最多让他人多等一个文件。计数只在本进程内。
 */
@Component
class UploadQueue {

    private static final Logger log = LoggerFactory.getLogger(UploadQueue.class);

    static final int MAX_UPLOADS_PER_ACCOUNT = 3;

    /** 等待的请求各占着一份临时文件，因此限制个数。 */
    static final int MAX_WAITING = 20;

    private final Duration maxWait;

    /** 只含有上传正在处理或等待的账号。 */
    private final Map<AccountKey, Account> accounts = new ConcurrentHashMap<>();

    private final Semaphore processing = new Semaphore(1, true);
    private final AtomicInteger waiting = new AtomicInteger();

    UploadQueue() {
        this(Duration.ofSeconds(30));
    }

    /** @param maxWait 等待的最长时间，含等本账号前一个文件 */
    UploadQueue(Duration maxWait) {
        this.maxWait = maxWait;
    }

    /**
     * 登记一个上传，响应之前须关闭返回的 {@link Place}。
     *
     * @throws BizException 该账号已有 3 个上传未完成 42901
     */
    Place enter(CurrentUser user) {
        AccountKey key = new AccountKey(user.accountType(), user.accountId());
        Account account = accounts.compute(key, (k, current) -> {
            Account entered = current == null ? new Account() : current;
            if (entered.uploads == MAX_UPLOADS_PER_ACCOUNT) {
                log.warn("too many concurrent uploads: {} {}", user.accountType(), user.accountId());
                throw BizException.of(ErrorCode.TOO_MANY_REQUESTS);
            }
            entered.uploads++;
            return entered;
        });
        return new Place(key, account);
    }

    /** 没有未完成的上传。 */
    boolean isIdle() {
        return accounts.isEmpty();
    }

    /** 等待的请求数（近似值）。 */
    int waitingCount() {
        return waiting.get();
    }

    private void leave(AccountKey key) {
        accounts.computeIfPresent(key, (k, account) -> --account.uploads == 0 ? null : account);
    }

    private void awaitTurn(Account account) {
        boolean isMyTurn = false;
        try {
            if (waiting.incrementAndGet() > MAX_WAITING) {
                log.warn("upload rejected: {} requests already waiting", MAX_WAITING);
                throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
            }
            long deadline = System.nanoTime() + maxWait.toNanos();
            if (account.processing.tryAcquire(maxWait.toNanos(), TimeUnit.NANOSECONDS)) {
                try {
                    isMyTurn = processing.tryAcquire(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
                } finally {
                    if (!isMyTurn) {
                        account.processing.release();
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            waiting.decrementAndGet();
        }
        if (!isMyTurn) {
            log.warn("upload rejected: interrupted or still waiting after {}", maxWait);
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    /** 一个已登记的上传。 */
    final class Place implements AutoCloseable {

        private final AccountKey key;
        private final Account account;

        private Place(AccountKey key, Account account) {
            this.key = key;
            this.account = account;
        }

        /**
         * 轮到时执行 {@code action}。
         *
         * @throws BizException 等待的请求过多、等待超时或线程被中断 26501
         */
        <T> T inTurn(Action<T> action) throws IOException {
            awaitTurn(account);
            try {
                return action.run();
            } finally {
                processing.release();
                account.processing.release();
            }
        }

        @Override
        public void close() {
            leave(key);
        }
    }

    @FunctionalInterface
    interface Action<T> {
        T run() throws IOException;
    }

    private record AccountKey(OperatorType type, long id) {}

    private static final class Account {

        private final Semaphore processing = new Semaphore(1, true);

        /** 未完成的上传数，只在 {@link #accounts} 的原子操作中读写。 */
        private int uploads;
    }
}
