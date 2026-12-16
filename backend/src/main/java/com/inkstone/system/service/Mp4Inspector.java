package com.inkstone.system.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.system.domain.MediaInfo;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.ReadableByteChannel;
import java.nio.file.Path;
import java.util.List;
import org.mp4parser.AbstractBoxParser;
import org.mp4parser.IsoFile;
import org.mp4parser.ParsableBox;
import org.mp4parser.SkipBox;
import org.mp4parser.boxes.iso14496.part12.HandlerBox;
import org.mp4parser.boxes.iso14496.part12.MediaBox;
import org.mp4parser.boxes.iso14496.part12.MediaHeaderBox;
import org.mp4parser.boxes.iso14496.part12.MovieBox;
import org.mp4parser.boxes.iso14496.part12.MovieHeaderBox;
import org.mp4parser.boxes.iso14496.part12.TrackBox;
import org.mp4parser.boxes.iso14496.part12.TrackHeaderBox;
import org.mp4parser.support.Matrix;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** 读取 mp4 的画面尺寸与时长；结构损坏、没有视频轨或读不出时长 → 26008。只读需要的几个头部盒，音视频数据跳过不读。 */
@Component
class Mp4Inspector {

    private static final Logger log = LoggerFactory.getLogger(Mp4Inspector.class);

    private static final String VIDEO_HANDLER = "vide";

    MediaInfo inspect(Path file) {
        try (FileChannel channel = FileChannel.open(file)) {
            MovieBox movie = new IsoFile(channel, new HeaderBoxParser(channel.size())).getMovieBox();
            if (movie == null) {
                throw new IOException("no moov box");
            }
            return read(movie);
        } catch (IOException | RuntimeException | AssertionError e) {
            // isoparser 对畸形内容多抛 RuntimeException；启用断言时（测试）还会因回写结果与原文不符抛 AssertionError
            log.debug("mp4 not readable", e);
            throw BizException.of(ErrorCode.FILE_CORRUPTED);
        }
    }

    private static MediaInfo read(MovieBox movie) throws IOException {
        MovieHeaderBox movieHeader = only(movie.getBoxes(MovieHeaderBox.class), "mvhd");
        long seconds = seconds(movieHeader.getDuration(), movieHeader.getTimescale());
        TrackHeaderBox videoTrack = null;
        for (TrackBox track : movie.getBoxes(TrackBox.class)) {
            MediaBox media = only(track.getBoxes(MediaBox.class), "mdia");
            // 取各轨中最长的：总时长写得比实际短时仍能发现超长
            MediaHeaderBox mediaHeader = only(media.getBoxes(MediaHeaderBox.class), "mdhd");
            seconds = Math.max(seconds, seconds(mediaHeader.getDuration(), mediaHeader.getTimescale()));
            HandlerBox handler = only(media.getBoxes(HandlerBox.class), "hdlr");
            if (videoTrack == null && VIDEO_HANDLER.equals(handler.getHandlerType())) {
                videoTrack = only(track.getBoxes(TrackHeaderBox.class), "tkhd");
            }
        }
        if (videoTrack == null || seconds == 0) {
            throw new IOException("no video track or unknown duration");
        }
        int width = (int) Math.round(videoTrack.getWidth());
        int height = (int) Math.round(videoTrack.getHeight());
        if (width <= 0 || height <= 0) {
            throw new IOException("invalid video size " + width + "x" + height);
        }
        int durationSec = (int) Math.min(seconds, Integer.MAX_VALUE);
        return isTransposed(videoTrack.getMatrix())
                ? new MediaInfo(height, width, durationSec)
                : new MediaInfo(width, height, durationSec);
    }

    /**
     * 手机竖拍的视频按横向存储，另以旋转矩阵注明显示方向；90° / 270° 时 a、d 为 0，b、c 不为 0。不与 {@link Matrix} 的旋转常量比较：实际文件
     * 的矩阵还带平移量。
     */
    private static boolean isTransposed(Matrix matrix) {
        // 文件中的顺序：a b u c d v x y w，各 4 字节
        ByteBuffer values = ByteBuffer.allocate(36);
        matrix.getContent(values);
        return values.getInt(0) == 0 && values.getInt(16) == 0 && values.getInt(4) != 0 && values.getInt(12) != 0;
    }

    /** 秒数，不足 1 秒进位：3 分钟零 0.1 秒即超过 3 分钟。 */
    private static long seconds(long duration, long timescale) throws IOException {
        if (duration < 0 || timescale <= 0) {
            throw new IOException("invalid duration " + duration + "/" + timescale);
        }
        return Math.ceilDiv(duration, timescale);
    }

    private static <T> T only(List<T> boxes, String type) throws IOException {
        if (boxes.size() != 1) {
            throw new IOException("expected one " + type + " box, found " + boxes.size());
        }
        return boxes.getFirst();
    }

    /**
     * 只构造所需的盒，其余一律跳过。不用 isoparser 自带的 {@code PropertyBoxParserImpl}：它从系统类加载器读取盒清单，在 Spring Boot 可执行
     * JAR 中读不到；并且会把 mdat 复制到临时文件。
     *
     * <p>isoparser 按盒头声明的长度直接分配内存，因此先检查长度：不得超出文件，需要读入的盒不得超过 {@link #MAX_HEADER_BOX_SIZE}。
     */
    private static final class HeaderBoxParser extends AbstractBoxParser {

        private static final long MAX_HEADER_BOX_SIZE = 64 * 1024;

        /** 盒总数上限，防止用大量空盒拖慢解析；正常文件只有几十个，分段文件每段 2 个。 */
        private static final int MAX_BOXES = 10_000;

        private final long fileSize;
        private int boxes;

        HeaderBoxParser(long fileSize) {
            this.fileSize = fileSize;
        }

        @Override
        public ParsableBox parseBox(ReadableByteChannel channel, String parentType) throws IOException {
            FileChannel file = (FileChannel) channel;
            if (file.position() < fileSize) {
                checkSize(file, parentType);
            }
            return super.parseBox(channel, parentType);
        }

        @Override
        public ParsableBox createBox(String type, byte[] userType, String parentType) {
            // 容器只在规定的上级之下展开，嵌套深度因此有限
            return switch (path(type, parentType)) {
                case "/moov" -> new MovieBox();
                case "moov/mvhd" -> new MovieHeaderBox();
                case "moov/trak" -> new TrackBox();
                case "trak/tkhd" -> new TrackHeaderBox();
                case "trak/mdia" -> new MediaBox();
                case "mdia/mdhd" -> new MediaHeaderBox();
                case "mdia/hdlr" -> new HandlerBox();
                default -> new SkipBox(type, userType, parentType);
            };
        }

        private void checkSize(FileChannel file, String parentType) throws IOException {
            if (++boxes > MAX_BOXES) {
                throw new IOException("too many boxes");
            }
            ByteBuffer header = ByteBuffer.allocate(16);
            file.read(header, file.position());
            header.flip();
            long size = Integer.toUnsignedLong(header.getInt());
            byte[] type = new byte[4];
            header.get(type);
            if (size == 1) {
                size = header.getLong();
            }
            if (size < 8 || size > fileSize - file.position()) {
                throw new IOException("invalid box size " + size);
            }
            if (size > MAX_HEADER_BOX_SIZE && isRead(IsoFile.bytesToFourCC(type), parentType)) {
                throw new IOException("header box too large: " + size);
            }
        }

        private static boolean isRead(String type, String parentType) {
            return switch (path(type, parentType)) {
                case "moov/mvhd", "trak/tkhd", "mdia/mdhd", "mdia/hdlr" -> true;
                default -> false;
            };
        }

        private static String path(String type, String parentType) {
            return (parentType == null ? "" : parentType) + "/" + type;
        }
    }
}
