package com.inkstone.system.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/** 子进程结果的传递与校验（architecture.md ADR-016）。 */
class MediaResultTest {

    static Stream<Arguments> results() {
        return Stream.of(
                Arguments.of(FileType.JPEG, MediaResult.ok(new MediaInfo(20_000, 1, null))),
                Arguments.of(FileType.MP4, MediaResult.ok(new MediaInfo(65_536, 1, Integer.MAX_VALUE))),
                Arguments.of(FileType.WEBP, MediaResult.corrupted()),
                Arguments.of(FileType.MP4, MediaResult.corrupted()),
                Arguments.of(FileType.PNG, MediaResult.tooLarge(Integer.MAX_VALUE, Integer.MAX_VALUE, 20_000)));
    }

    @ParameterizedTest
    @MethodSource("results")
    @DisplayName("写出的一行能原样读回，且不超过长度上限")
    void roundTrips(FileType type, MediaResult result) {
        String line = result.toLine();
        assertThat(MediaResult.parse(line, type)).contains(result);
        assertThat(line.length()).isLessThanOrEqualTo(MediaResult.MAX_LINE_LENGTH);
    }

    @ParameterizedTest
    @CsvSource({
        "PNG,''",
        "PNG,OK",
        "PNG,OK 8 8",
        "PNG,OK 8 8 0 0 0",
        "PNG,ok 8 8 0 0",
        "PNG,FINE 8 8 0 0",
        "PNG,OK 8  8 0 0",
        "PNG,'OK 8 8 0 0\n'",
        "PNG,'x\nOK 8 8 0 0'",
        "PNG,OK -8 8 0 0",
        "PNG,OK 0x8 8 0 0",
        "PNG,OK ٨ 8 0 0",
        "PNG,OK 0 8 0 0",
        "PNG,OK 20001 8 0 0",
        "PNG,OK 8 20001 0 0",
        "PNG,OK 2147483648 8 0 0",
        "PNG,OK 8 8 60 0",
        "PNG,OK 8 8 0 100",
        "MP4,OK 640 360 0 0",
        "MP4,OK 65537 360 60 0",
        "PNG,CORRUPTED 8 8 0 0",
        "PNG,TOO_LARGE 0 30000 0 7000",
        "PNG,TOO_LARGE 30000 30000 0 0",
        "PNG,TOO_LARGE 30000 30000 0 20001",
        "PNG,TOO_LARGE 30000 30000 9 7000",
        "MP4,TOO_LARGE 30000 30000 0 7000"
    })
    @DisplayName("格式不符或取值超出范围 → 没有结果")
    void rejectsImplausible(FileType type, String line) {
        assertThat(MediaResult.parse(line, type)).isEmpty();
    }
}
