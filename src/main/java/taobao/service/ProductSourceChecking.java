package taobao.service;

import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyAdapter;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;

import taobao.pojo.result.TaobaoCompareSkuDetailResult;
import taobao.pojo.type.TaobaoSkuDetailCompareResultType;
import taobao.service.old.FindChrome;
import toolPack.ioHandle.FileUtilCustom;

@SuppressWarnings("deprecation")
public class ProductSourceChecking {

	private static Robot robot = null;
	private static Clipboard clipboard = null;
	private static Integer nextPageLoadingDelay = 3000;
	private static Double randomDelayRate = 3D;
	private static final int NEW_SKU_MAX_RETRY = 2;
	private static final Random RANDOM = new Random();// === 新增：用于控制暂停/继续的变量 ===
	private static volatile boolean isPaused = false;
	private static boolean isCtrlPressed = false;
	private static final Pattern PRODUCT_ID_PATTERN = Pattern.compile("Product ID:\\s*([A-Za-z0-9_-]+)");

	public static void main(String[] args) {
		initGlobalKeyListener();
		SkuDetailFileMoving.moveNewDetailToOld();
		SkuFileCleaner.main(args);
		try {
			robot = new Robot();
		} catch (Exception e) {
			e.printStackTrace();
			return;
		}

		System.out.println("脚本已启动，等待 3 秒以便你切换到目标窗口...");
		System.out.println("【提示】运行过程中随时可以按 [Ctrl + F8] 暂停或继续任务。");
		robot.delay(3000); // 延迟 3 秒，留出时间让你把光标放到输入框

		List<String> sourceIdList = null;
		sourceIdList = SourceIdList.getIdList();
		handleChecking(sourceIdList);

		sourceIdList = getFailedCaseSourceIdList();
		if (sourceIdList != null && sourceIdList.size() > 0) {
			handleChecking(sourceIdList);
		}

		RobotScript.openNewTab(robot);
		RobotScript.openNewTab(robot);

		// 任务结束后注销全局监听
		try {
			GlobalScreen.unregisterNativeHook();
		} catch (NativeHookException e) {
			e.printStackTrace();
		}
	}

	/**
	 * 初始化全局键盘监听
	 */
	private static void initGlobalKeyListener() {
		// 关闭 JNativeHook 的日志输出，避免控制台被刷屏
		Logger logger = Logger.getLogger(GlobalScreen.class.getPackage().getName());
		logger.setLevel(Level.OFF);
		logger.setUseParentHandlers(false);

		try {
			GlobalScreen.registerNativeHook();
		} catch (NativeHookException ex) {
			System.err.println("注册全局键盘钩子失败: " + ex.getMessage());
			System.exit(1);
		}

		GlobalScreen.addNativeKeyListener(new NativeKeyAdapter() {
			@Override
			public void nativeKeyPressed(NativeKeyEvent e) {
				if (e.getKeyCode() == NativeKeyEvent.VC_CONTROL || e.getKeyCode() == NativeKeyEvent.VC_CONTROL) {
					isCtrlPressed = true;
				}
				// 检测 Ctrl + F8
				if (isCtrlPressed && e.getKeyCode() == NativeKeyEvent.VC_F8) {
					isPaused = !isPaused;
					if (isPaused) {
						System.out.println("\n >>> 【任务已暂停】 (按 Ctrl + F8 继续) <<< \n");
					} else {
						System.out.println("\n >>> 【任务已继续】 <<< \n");
					}
				}
			}

			@Override
			public void nativeKeyReleased(NativeKeyEvent e) {
				if (e.getKeyCode() == NativeKeyEvent.VC_CONTROL || e.getKeyCode() == NativeKeyEvent.VC_CONTROL) {
					isCtrlPressed = false;
				}
			}
		});
	}

	/**
	 * 检查暂停状态：如果处于暂停状态，则让当前线程进入无限等待直到解除暂停
	 */
	private static void checkPaused() {
		while (isPaused) {
			try {
				Thread.sleep(500); // 每 0.5 秒检查一次状态，释放 CPU
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			}
		}
	}

	private static void saveDetailFile(String productId, String message) {
		FileUtilCustom ioUtil = new FileUtilCustom();
		File folder = new File(TaobaoOption.UPDATE_INFO.toString());
		if (!folder.exists()) {
			folder.mkdirs();
		}
		ioUtil.byteToFile(message.getBytes(StandardCharsets.UTF_8),
				TaobaoOption.UPDATE_INFO.toString() + "/" + productId + ".txt");
	}

	/**
	 * 带有随机浮动的延时方法
	 * 
	 * @_param baseDelay 基础延时（毫秒）
	 */
	private static void randomizedDelay(Robot robot, int baseDelay) {
		int additionalDelay = (int) (baseDelay * RANDOM.nextDouble() * randomDelayRate);
		int finalDelay = baseDelay + additionalDelay;
		robot.delay(finalDelay);
	}

	private static void handleChecking(List<String> sourceIdList) {
		if (TaobaoOption.randomFlag) {
			Collections.shuffle(sourceIdList, RANDOM);
			System.out.println("已开启随机顺序执行模式 (randomFlag = true)");
		}

		clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
		StringSelection stringSelection = null;

		for (int i = TaobaoOption.start; i < TaobaoOption.end && i < sourceIdList.size(); i++) {
			checkPaused();
			
			try {
				FindChrome.findAndMax();
				robot.delay(300);
			} catch (Exception e) {
				e.printStackTrace();
			}

			System.out.println("Index: " + (i + 1) + "/" + sourceIdList.size());
			String sourceIdStr = sourceIdList.get(i);
			System.out.println(sourceIdStr);

			boolean downloaded = RobotScript.downloadSkuDetailFile(robot, clipboard, stringSelection, sourceIdStr);
			if (!downloaded) {
				String msg = "productID: " + sourceIdStr + ", 已消失";
				saveDetailFile(sourceIdStr, msg);
				checkPaused();
				randomizedDelay(robot, nextPageLoadingDelay);
				continue;
			}

			TaobaoCompareSkuDetailResult result = null;
			TaobaoSkuDetailCompareResultType type = null;

			// 首次 + 最多重试 2 次（共最多 3 次尝试）
			for (int attempt = 0; attempt <= NEW_SKU_MAX_RETRY; attempt++) {
				if (attempt > 0) {
					checkPaused();
					System.out.println("新 SKU 未找到，开始第 " + attempt + " 次重试（共最多 " + NEW_SKU_MAX_RETRY + " 次）: " + sourceIdStr);
					boolean retryDownloaded = RobotScript.downloadSkuDetailFile(robot, clipboard, stringSelection, sourceIdStr);
					if (!retryDownloaded) {
						System.out.println("第 " + attempt + " 次重试下载失败: " + sourceIdStr);
						continue;
					}
				}

				checkPaused();
				robot.delay(3000);
				SkuDetailFileMoving.moveToOptionFile();
				robot.delay(1000);

				result = SkuDataHandler.compareSkuDetail(sourceIdStr);
				type = (result != null) ? result.getType() : null;

				// 只要不是 NO_NEW_SKU，说明已成功下载并进入有效比对流程，跳出重试循环
				if (!TaobaoSkuDetailCompareResultType.NO_NEW_SKU.equals(type)) {
					break;
				}
			}

			if (TaobaoSkuDetailCompareResultType.NO_NEW_SKU.equals(type) || type == null) {
				// 重试 2 次后仍未找到新 SKU，写入含关键字的提示信息以便后续排查/重试
				String failMsg = (result != null && result.getMessage() != null)
						? result.getMessage()
						: ("Product ID: " + sourceIdStr + " -> 新 SKU 信息文件未找到或为空，重试 " + NEW_SKU_MAX_RETRY + " 次后仍失败。");
				saveDetailFile(sourceIdStr, failMsg);
			} else {
				// 成功下载并获取对比信息，删除对应的 txt 文件
				deleteDetailFile(sourceIdStr);

				// 若存在差异等非 NORMAL 结果，按需写入 result.getMessage()
				if (!TaobaoSkuDetailCompareResultType.NORMAL.equals(type)) {
					String detailMsg = (result.getMessage() != null) ? result.getMessage() : "";
					saveDetailFile(sourceIdStr, detailMsg);
				}
			}

			checkPaused();
			randomizedDelay(robot, nextPageLoadingDelay);
		}
	}

	private static List<String> getFailedCaseSourceIdList() {
		Path dirPath = Paths.get(TaobaoOption.UPDATE_INFO.toString()); // 例如: Paths.get("D:/logs/products")
		List<String> productIds = new ArrayList<>();
		;
		try {
			productIds = extractProductIds(dirPath, false, true);
		} catch (IOException e) {
			e.printStackTrace();
		}

		System.out.println("共提取数量: " + productIds.size());
		productIds.forEach(System.out::println);
		return productIds;
	}

	/**
	 * 从指定目录的 .txt 文件中提取 Product ID
	 *
	 * @param directory   目标目录
	 * @param recursive   是否递归子目录
	 * @param deduplicate 是否去重（保留首次出现顺序）
	 * @return Product ID 列表
	 */
	public static List<String> extractProductIds(Path directory, boolean recursive, boolean deduplicate)
			throws IOException {
		if (!Files.exists(directory) || !Files.isDirectory(directory)) {
			throw new IllegalArgumentException("目录不存在或不是有效文件夹: " + directory);
		}

		int maxDepth = recursive ? Integer.MAX_VALUE : 1;
		Set<String> uniqueIds = new LinkedHashSet<>();
		List<String> orderedIds = new ArrayList<>();

		try (Stream<Path> walk = Files.walk(directory, maxDepth)) {
			List<Path> txtFiles = walk.filter(Files::isRegularFile)
					.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".txt")).toList();

			for (Path file : txtFiles) {
				extractFromFile(file, deduplicate ? uniqueIds : null, orderedIds);
			}
		}

		return deduplicate ? new ArrayList<>(uniqueIds) : orderedIds;
	}

	private static void extractFromFile(Path file, Set<String> uniqueIds, List<String> orderedIds) {
		// 使用 BufferedReader 按行读取，避免大文件一次性加载撑爆内存
		try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (!line.contains("新 SKU 信息文件未找到或为")) {
					continue;
				}
				Matcher matcher = PRODUCT_ID_PATTERN.matcher(line);
				while (matcher.find()) {
					String id = matcher.group(1);
					if (uniqueIds != null) {
						uniqueIds.add(id);
					} else {
						orderedIds.add(id);
					}
				}
			}
		} catch (IOException e) {
			System.err.println("读取文件失败: " + file + "，原因: " + e.getMessage());
		}
	}

	private static void deleteDetailFile(String productId) {
		Path txtPath = Paths.get(TaobaoOption.UPDATE_INFO.toString(), productId + ".txt");
		try {
			boolean deleted = Files.deleteIfExists(txtPath);
			if (deleted) {
				System.out.println("已删除对应记录文件: " + txtPath);
			}
		} catch (IOException e) {
			System.err.println("删除记录文件失败: " + txtPath + "，原因: " + e.getMessage());
		}
	}
}
