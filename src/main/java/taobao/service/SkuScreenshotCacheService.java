package taobao.service;

import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import javax.imageio.ImageIO;

/**
 * 独立负责点击前后截图的内存缓存、失败落盘与成功清理。
 */
public class SkuScreenshotCacheService {

	private static final int DEFAULT_MAX_CACHED_PRODUCTS = 200;
	private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

	private final int maxCachedProducts;
	private final Map<String, ProductRoundBuffer> cache;
	private volatile String currentProductId;

	public SkuScreenshotCacheService() {
		this(DEFAULT_MAX_CACHED_PRODUCTS);
	}

	public SkuScreenshotCacheService(int maxCachedProducts) {
		this.maxCachedProducts = Math.max(1, maxCachedProducts);
		this.cache = Collections.synchronizedMap(new LinkedHashMap<String, ProductRoundBuffer>(64, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, ProductRoundBuffer> eldest) {
				return size() > SkuScreenshotCacheService.this.maxCachedProducts;
			}
		});
	}

	/**
	 * 开启某个 productId 的本轮截图缓冲（会覆盖该 productId 之前的未清理缓存）。
	 */
	public void beginRound(String productId) {
		if (productId == null || productId.isBlank()) {
			return;
		}
		this.currentProductId = productId;
		cache.put(productId, new ProductRoundBuffer(productId));
	}

	/**
	 * 点击前截图并写入当前 productId 的内存缓存。
	 */
	public void captureBeforeClick(Robot robot, String actionTag) {
		capture(robot, "before", actionTag);
	}

	/**
	 * 点击后截图并写入当前 productId 的内存缓存。
	 */
	public void captureAfterClick(Robot robot, String actionTag) {
		capture(robot, "after", actionTag);
	}

	/**
	 * 下载/比对失败时，按 productId + 时间保存本轮截图并移出内存缓存。
	 */
	public int saveOnFailure(String productId, String reason) {
		String targetId = (productId != null && !productId.isBlank()) ? productId : currentProductId;
		if (targetId == null) {
			return 0;
		}
		ProductRoundBuffer buffer = cache.remove(targetId);
		if (buffer == null || buffer.entries.isEmpty()) {
			System.out.println("无内存截图可保存: " + targetId + " (" + reason + ")");
			return 0;
		}

		Path productDir = TaobaoOption.SCREENSHOT.resolve(targetId);
		int savedCount = 0;
		try {
			Files.createDirectories(productDir);
			for (ScreenshotEntry entry : buffer.entries) {
				String safeTag = sanitizeTag(entry.actionTag);
				String fileName = String.format("%s_%s_%02d_%s_%s.png", targetId, entry.capturedAt.format(TS_FORMAT),
						entry.clickSeq, safeTag, entry.phase);
				Files.write(productDir.resolve(fileName), entry.pngBytes);
				savedCount++;
			}
			System.out.printf("下载失败（%s），已保存 %d 张截图至: %s%n", reason, savedCount, productDir);
		} catch (IOException e) {
			System.err.println("保存失败截图目录失败: " + productDir + "，原因: " + e.getMessage());
		}
		return savedCount;
	}

	/**
	 * 下载/比对成功后，清理该 productId 的内存缓存。
	 */
	public void discardOnSuccess(String productId) {
		if (productId != null && !productId.isBlank()) {
			cache.remove(productId);
		}
	}

	/**
	 * 清空全部内存缓存（如批尾或异常退出时）。
	 */
	public void clearAll() {
		cache.clear();
		currentProductId = null;
	}

	private void capture(Robot robot, String phase, String actionTag) {
		String productId = this.currentProductId;
		if (robot == null || productId == null) {
			return;
		}
		ProductRoundBuffer buffer = cache.computeIfAbsent(productId, ProductRoundBuffer::new);
		try {
			Rectangle screenRect = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
			BufferedImage image = robot.createScreenCapture(screenRect);
			ByteArrayOutputStream baos = new ByteArrayOutputStream();
			ImageIO.write(image, "png", baos);

			int seq = "before".equals(phase) ? buffer.clickSeq.incrementAndGet() : Math.max(1, buffer.clickSeq.get());
			ScreenshotEntry entry = new ScreenshotEntry(seq, phase, actionTag, baos.toByteArray(), LocalDateTime.now());
			buffer.entries.add(entry);
		} catch (Exception e) {
			System.err.println("内存截图失败 [" + productId + "/" + phase + "/" + actionTag + "]: " + e.getMessage());
		}
	}

	private static String sanitizeTag(String tag) {
		if (tag == null || tag.isBlank()) {
			return "click";
		}
		return tag.replaceAll("[^A-Za-z0-9_-]", "_");
	}

	private static final class ProductRoundBuffer {
		@SuppressWarnings("unused")
		final String productId;
		final AtomicInteger clickSeq = new AtomicInteger(0);
		final List<ScreenshotEntry> entries = Collections.synchronizedList(new ArrayList<>());

		ProductRoundBuffer(String productId) {
			this.productId = productId;
		}
	}

	private static final class ScreenshotEntry {
		final int clickSeq;
		final String phase;
		final String actionTag;
		final byte[] pngBytes;
		final LocalDateTime capturedAt;

		ScreenshotEntry(int clickSeq, String phase, String actionTag, byte[] pngBytes, LocalDateTime capturedAt) {
			this.clickSeq = clickSeq;
			this.phase = phase;
			this.actionTag = actionTag;
			this.pngBytes = pngBytes;
			this.capturedAt = capturedAt;
		}
	}
}