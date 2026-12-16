package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.support.Latches;
import com.inkstone.support.Poll;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** 上传处理的排队规则（api/system.md 4.4「处理资源」第 2～4 条）。 */
@Timeout(30)
class UploadQueueTest {

    private static final CurrentUser ATTACKER = buyer(1);
    private static final CurrentUser VICTIM = buyer(2);

    private final UploadQueue queue = new UploadQueue(Duration.ofSeconds(20));
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    /** 处理完成的先后。 */
    private final List<String> processed = Collections.synchronizedList(new ArrayList<>());

    @AfterEach
    void everyPlaceIsReturned() {
        executor.close();
        assertThat(queue.isIdle()).isTrue();
        assertThat(queue.waitingCount()).isZero();
        assertThat(upload(queue, VICTIM, "after")).isNull();
    }

    @Test
    @DisplayName("每账号同时处理中的上传最多 3 个，第 4 个 → 42901；按「端 + 账号」计，完成一个即可再传")
    void limitsUploadsPerAccount() {
        List<UploadQueue.Place> places = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            places.add(queue.enter(ATTACKER));
        }
        assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> queue.enter(ATTACKER))
                .extracting(BizException::getErrorCode)
                .isEqualTo(ErrorCode.TOO_MANY_REQUESTS);
        queue.enter(new CurrentUser(OperatorType.MERCHANT, ATTACKER.accountId(), "digest"))
                .close();

        places.removeFirst().close();
        places.add(queue.enter(ATTACKER));
        places.forEach(UploadQueue.Place::close);
    }

    @Test
    @DisplayName("同一账号的多个上传依次处理，只占一个排队位置：后到的他人排在它的第 2 个之前")
    void accountCannotCrowdOutOthers() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        Future<ErrorCode> first = occupy(ATTACKER, "attacker-1", release);
        Future<ErrorCode> second = waitInQueue(ATTACKER, "attacker-2", 1);
        Future<ErrorCode> third = waitInQueue(ATTACKER, "attacker-3", 2);
        Future<ErrorCode> victim = waitInQueue(VICTIM, "victim", 3);

        release.countDown();
        for (Future<ErrorCode> upload : List.of(first, second, third, victim)) {
            assertThat(upload.get()).isNull();
        }
        assertThat(processed).containsExactly("attacker-1", "victim", "attacker-2", "attacker-3");
    }

    @Test
    @DisplayName("已有 20 个在等待时，再来的立即 → 26501；先前等待的不受影响")
    void rejectsWhenTooManyAreWaiting() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        List<Future<ErrorCode>> uploads = new ArrayList<>();
        uploads.add(occupy(buyer(100), "running", release));
        for (int i = 1; i <= 20; i++) {
            uploads.add(waitInQueue(buyer(100 + i), "waiting-" + i, i));
        }

        long start = System.nanoTime();
        assertThat(upload(queue, VICTIM, "rejected")).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(5));

        release.countDown();
        for (Future<ErrorCode> upload : uploads) {
            assertThat(upload.get()).isNull();
        }
        assertThat(processed).hasSize(21).doesNotContain("rejected");
    }

    @Test
    @DisplayName("等待超时 → 26501：等全局名额与等本账号前一个文件合计计时")
    void timesOut() throws Exception {
        UploadQueue impatient = new UploadQueue(Duration.ofMillis(500));
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch started = new CountDownLatch(1);
        Future<ErrorCode> running = executor.submit(() -> upload(impatient, ATTACKER, () -> {
            started.countDown();
            Latches.awaitIgnoringInterrupts(release);
        }));
        Latches.awaitIgnoringInterrupts(started);

        long start = System.nanoTime();
        assertThat(upload(impatient, ATTACKER, "same account")).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        assertThat(upload(impatient, VICTIM, "other account")).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isBetween(Duration.ofSeconds(1), Duration.ofSeconds(5));

        release.countDown();
        assertThat(running.get()).isNull();
        assertThat(upload(impatient, ATTACKER, "later")).isNull();
        assertThat(upload(impatient, VICTIM, "later")).isNull();
        assertThat(impatient.isIdle()).isTrue();
    }

    @Test
    @DisplayName("等待中被中断 → 26501，中断标志保留，名额不丢失")
    void interruptedWhileWaiting() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        Future<ErrorCode> running = occupy(ATTACKER, "running", release);
        boolean[] isInterrupted = new boolean[1];
        ErrorCode[] error = new ErrorCode[1];
        for (CurrentUser user : List.of(ATTACKER, VICTIM)) {
            Thread request = Thread.ofVirtual().start(() -> {
                error[0] = upload(queue, user, "interrupted");
                isInterrupted[0] = Thread.currentThread().isInterrupted();
            });
            Poll.until(Duration.ofSeconds(10), "request waiting", () -> queue.waitingCount() == 1);
            request.interrupt();
            assertThat(request.join(Duration.ofSeconds(10))).isTrue();
            assertThat(error[0]).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
            assertThat(isInterrupted[0]).isTrue();
        }
        release.countDown();
        assertThat(running.get()).isNull();
        assertThat(upload(queue, ATTACKER, "later")).isNull();
        assertThat(processed).containsExactly("running", "later");
    }

    @Test
    @DisplayName("处理中抛出异常：异常原样抛出，名额归还")
    void returnsTurnOnFailure() {
        for (Exception failure : List.of(new IOException("io"), new IllegalStateException("bug"))) {
            assertThatThrownBy(() -> {
                        try (UploadQueue.Place place = queue.enter(ATTACKER)) {
                            place.inTurn(() -> {
                                if (failure instanceof IOException io) {
                                    throw io;
                                }
                                throw (RuntimeException) failure;
                            });
                        }
                    })
                    .isSameAs(failure);
        }
        assertThat(upload(queue, ATTACKER, "later")).isNull();
    }

    /** 开始处理后不结束，直到 {@code release}；返回时已在处理中。 */
    private Future<ErrorCode> occupy(CurrentUser user, String name, CountDownLatch release) {
        CountDownLatch started = new CountDownLatch(1);
        Future<ErrorCode> upload = executor.submit(() -> upload(queue, user, () -> {
            started.countDown();
            Latches.awaitIgnoringInterrupts(release);
            processed.add(name);
        }));
        Latches.awaitIgnoringInterrupts(started);
        return upload;
    }

    /** 返回时已在等待，等待总数为 {@code expectedWaiting}。 */
    private Future<ErrorCode> waitInQueue(CurrentUser user, String name, int expectedWaiting) {
        CompletableFuture<Thread> thread = new CompletableFuture<>();
        Future<ErrorCode> upload = executor.submit(() -> {
            thread.complete(Thread.currentThread());
            return upload(queue, user, name);
        });
        // 计数先于入队：线程已挂起才算真正排进队列，后面才能断言先后
        Poll.until(
                Duration.ofSeconds(10),
                name + " waiting",
                () -> queue.waitingCount() == expectedWaiting
                        && thread.join().getState() == Thread.State.TIMED_WAITING);
        return upload;
    }

    private ErrorCode upload(UploadQueue target, CurrentUser user, String name) {
        return upload(target, user, () -> processed.add(name));
    }

    /** 返回失败的错误码，成功为 null。 */
    private static ErrorCode upload(UploadQueue target, CurrentUser user, Runnable action) {
        try (UploadQueue.Place place = target.enter(user)) {
            place.inTurn(() -> {
                action.run();
                return null;
            });
            return null;
        } catch (BizException e) {
            return e.getErrorCode();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static CurrentUser buyer(long id) {
        return new CurrentUser(OperatorType.BUYER, id, "digest");
    }
}
