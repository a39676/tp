package taobao.service;

import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Random;

import auxiliaryCommon.pojo.result.CommonResult;

public class RobotScript {

	public static final SkuScreenshotCacheService SCREENSHOT_CACHE = new SkuScreenshotCacheService();

	private static Integer normalDelay = 500;
	private static Integer pageLoadingDelay = 10000;
	private static Double randomDelayRate = 0.33;
	private static final Random random = new Random();

	/**
	 * 带有随机浮动（0% ~ 20%）的延时方法
	 * 
	 * @_param baseDelay 基础延时（毫秒）
	 */
	private static void randomizedDelay(Robot robot, int baseDelay) {
		// 计算 0% 到 20% 的额外随机毫秒数
		int additionalDelay = (int) (baseDelay * random.nextDouble() * randomDelayRate);
		int finalDelay = baseDelay + additionalDelay;
		robot.delay(finalDelay);
	}

	public static void downloadSkuDetailFile2(Robot robot, Clipboard clipboard, StringSelection stringSelection,
			String sourceIdStr) {
		robot.mouseMove(TaobaoOption.closeTagBtn.getX(), TaobaoOption.closeTagBtn.getY());
	}

	public static CommonResult downloadSkuDetailFile(Robot robot, Clipboard clipboard, StringSelection stringSelection,
			String sourceIdStr) {

		visitNewUrl(robot, clipboard, stringSelection, sourceIdStr);

		CommonResult urlMatchResult = urlNotChange(robot, sourceIdStr);
		if (urlMatchResult.isFail()) {
			// 再次尝试访问
			visitNewUrl(robot, clipboard, stringSelection, sourceIdStr);
			// 再次确认URL是否跳转
			urlMatchResult = urlNotChange(robot, sourceIdStr);
			if (urlMatchResult.isFail()) {
				return urlMatchResult;
			}
		}

		// 鼠标移动到 "复制SKU"
		robot.mouseMove(TaobaoOption.copySkuBtn.getX(), TaobaoOption.copySkuBtn.getY());
		randomizedDelay(robot, normalDelay);
		clickWithCapture(robot, "copySkuBtn", pageLoadingDelay); // 等待"复制SKU"列表子页面加载
		randomizedDelay(robot, pageLoadingDelay); // 等待"复制SKU"列表子页面加载

		// 勾选所有SKU
		robot.mouseMove(TaobaoOption.allSkuCheckBox.getX(), TaobaoOption.allSkuCheckBox.getY());
		randomizedDelay(robot, normalDelay);
		clickWithCapture(robot, "allSkuCheckBox", normalDelay);
		randomizedDelay(robot, normalDelay);

		// 点击"复制导出"
		robot.mouseMove(TaobaoOption.exportBtn.getX(), TaobaoOption.exportBtn.getY());
		randomizedDelay(robot, normalDelay);
		clickWithCapture(robot, "exportBtn", normalDelay);
		randomizedDelay(robot, normalDelay);

		// 点击"导出文本"
		robot.mouseMove(TaobaoOption.exportAsTextBtn.getX(), TaobaoOption.exportAsTextBtn.getY());
		randomizedDelay(robot, normalDelay);
		clickWithCapture(robot, "exportAsTextBtn", normalDelay);
		randomizedDelay(robot, normalDelay);

		// 点击"空白处"
		robot.mouseMove(TaobaoOption.blankPlace.getX(), TaobaoOption.blankPlace.getY());
		randomizedDelay(robot, normalDelay);
		clickWithCapture(robot, "blankPlace", normalDelay);
		randomizedDelay(robot, normalDelay);

		// 30% 概率调用 scrollToEnd
		if (random.nextDouble() < 0.3) {
			robot.mouseMove(TaobaoOption.bottomRecomendBar.getX(), TaobaoOption.bottomRecomendBar.getY());
			randomizedDelay(robot, normalDelay);

			scrollToEnd(robot);

			randomizedDelay(robot, normalDelay);
			clickWithCapture(robot, "bottomRecomendBar", pageLoadingDelay); // 等待页面加载

			randomizedDelay(robot, pageLoadingDelay); // 等待页面加载

			// 尝试点击关闭标签, 多次位移点击 防止关闭按钮位移
			// 如果直接使用 CTRL + W 可能会在未打开新标签的情况下，关闭整个浏览器
			robot.mouseMove(TaobaoOption.closeTagBtn.getX(), TaobaoOption.closeTagBtn.getY());
			int tryClickCount = 15;
			for (int i = 0; i < tryClickCount; i++) {
				randomizedDelay(robot, normalDelay);
				if (i == 0) {
					clickWithCapture(robot, "closeTagBtn_" + i, 0);
				} else if (i == tryClickCount - 1) {
					clickWithCapture(robot, "closeTagBtn_" + i, 0);
				} else {
					robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
					robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
				}
				robot.mouseMove(TaobaoOption.closeTagBtn.getX() + i * 4, TaobaoOption.closeTagBtn.getY());
			}
		}
		CommonResult r = new CommonResult();
		r.setIsSuccess();
		return r;
	}

	private static void visitNewUrl(Robot robot, Clipboard clipboard, StringSelection stringSelection,
			String sourceIdStr) {
		clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
		String targetUrl = "https://detail.1688.com/offer/" + sourceIdStr + ".html";

//		到地址栏
		robot.keyPress(KeyEvent.VK_CONTROL);
		robot.keyPress(KeyEvent.VK_L);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_L);
		robot.keyRelease(KeyEvent.VK_CONTROL);
		randomizedDelay(robot, normalDelay);

		// 更新 URL 到剪贴板
		stringSelection = new StringSelection(targetUrl);
		clipboard.setContents(stringSelection, null);

		// ctrl + a v
		robot.keyPress(KeyEvent.VK_CONTROL);
		robot.keyPress(KeyEvent.VK_A);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_A);
		robot.keyRelease(KeyEvent.VK_CONTROL);
		randomizedDelay(robot, normalDelay);
		robot.keyPress(KeyEvent.VK_CONTROL);
		robot.keyPress(KeyEvent.VK_V);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_V);
		robot.keyRelease(KeyEvent.VK_CONTROL);
		randomizedDelay(robot, normalDelay);
		// enter
		robot.keyPress(KeyEvent.VK_ENTER);
		robot.keyRelease(KeyEvent.VK_ENTER);
		randomizedDelay(robot, pageLoadingDelay); // 等待页面加载
	}

	private static void scrollToEnd(Robot robot) {
		for (int i = 0; i < 18; i++) {
			robot.mouseWheel(28);
			randomizedDelay(robot, normalDelay);
		}
	}

	private static CommonResult urlNotChange(Robot robot, String sourceIdStr) {
		CommonResult r = new CommonResult();
//		到地址栏
		robot.keyPress(KeyEvent.VK_CONTROL);
		robot.keyPress(KeyEvent.VK_L);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_L);
		randomizedDelay(robot, normalDelay);

		robot.keyPress(KeyEvent.VK_A);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_A);
		randomizedDelay(robot, normalDelay);

		robot.keyPress(KeyEvent.VK_C);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_C);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_CONTROL);
		randomizedDelay(robot, normalDelay);

		// 1. 获取系统剪贴板实例
		Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

		// 2. 获取剪贴板中的内容
		Transferable contents = clipboard.getContents(null);

		// 3. 检查内容是否为空，以及是否支持字符串格式
		if (contents != null && contents.isDataFlavorSupported(DataFlavor.stringFlavor)) {
			try {
				// 4. 提取字符串内容
				String urlInAddress = String.valueOf(contents.getTransferData(DataFlavor.stringFlavor));

				if (urlInAddress != null && urlInAddress.contains(sourceIdStr)) {
					r.setIsSuccess();
				} else {
					r.setMessage("product ID: " + sourceIdStr + ", 跳转至: " + urlInAddress);
				}
				return r;

			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		r.setMessage("content 内容异常");
		return r;
	}

	public static void openNewTab(Robot robot) {
		robot.keyPress(KeyEvent.VK_CONTROL);
		randomizedDelay(robot, normalDelay);
		robot.keyPress(KeyEvent.VK_T);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_T);
		randomizedDelay(robot, normalDelay);
		robot.keyRelease(KeyEvent.VK_CONTROL);
		randomizedDelay(robot, normalDelay);
	}

	private static void clickWithCapture(Robot robot, String actionTag, int postClickDelayMs) {
		SCREENSHOT_CACHE.captureBeforeClick(robot, actionTag);
		robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
		if (postClickDelayMs > 0) {
			randomizedDelay(robot, postClickDelayMs);
		}
		SCREENSHOT_CACHE.captureAfterClick(robot, actionTag);
	}
}
