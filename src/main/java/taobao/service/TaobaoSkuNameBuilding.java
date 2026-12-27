package taobao.service;

import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import taobao.pojo.type.TaobaoSkuNameBuildingType;
import toolPack.ioHandle.FileUtilCustom;

public class TaobaoSkuNameBuilding {

	private static List<String> list = new ArrayList<>();
	private static int delay = 200;
	private static TaobaoSkuNameBuildingType workType = TaobaoSkuNameBuildingType.CREAM_GLUE_EDITING;
	private static Boolean numberFlag = null;
	private static Boolean replaceDuplicateFlag = null;
	// 添加统一后缀
	private static List<String> customSuffixes = new ArrayList<>();
	// 将文本封装成 StringSelection 对象
	private static StringSelection stringSelection = null;
	private static Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
	private static Robot robot = null;
	private static Point lastMousePoint = null;
	private static int startIndex = 0;

	static {
		customSuffixes.add("5个");
	}

	public static void main(String[] args) throws InterruptedException {
		baseSetting();
		getLines();
		copying();
	}

	private static void baseSetting() {
		if (TaobaoSkuNameBuildingType.CREAM_GLUE_EDITING.equals(workType)) {
			if (numberFlag == null) {
				numberFlag = false;
			}
			if (replaceDuplicateFlag == null) {
				replaceDuplicateFlag = true;
			}
			if (customSuffixes == null || customSuffixes.isEmpty()) {
				customSuffixes = List.of(" 5个", " 10个", " 20个");
			}
		} else if (TaobaoSkuNameBuildingType.BEAD_CREATING.equals(workType)
				|| TaobaoSkuNameBuildingType.BEAD_EDITING.equals(workType)) {
			if (numberFlag == null) {
				numberFlag = true;
			}
			if (replaceDuplicateFlag == null) {
				replaceDuplicateFlag = true;
			}
			if (customSuffixes == null) {
				customSuffixes = List.of("");
			}
		}
	}

	private static void getLines() {
		FileUtilCustom ioUtil = new FileUtilCustom();
		String content = ioUtil.getStringFromFile(System.getProperty("user.home") + "/tmp/tmp.txt");
		String[] linesArray = content.split(System.lineSeparator());

		list.clear();
		List<String> baseNames = new ArrayList<>();

		for (String line : linesArray) {
			if (StringUtils.isNotBlank(line)) {
				if (line.startsWith("¥") || line.startsWith("库存") || line.equals("0")) {
					continue;
				}
				baseNames.add(line.trim());
			}
		}

		if (Boolean.TRUE.equals(replaceDuplicateFlag)) {
			System.out.println(removeCommonAffixOrSubstring(baseNames));
		}

		for (int i = 0; i < baseNames.size(); i++) {
			String line = baseNames.get(i);
			if (!line.contains("#") && Boolean.TRUE.equals(numberFlag)) {
				line = i + "# " + line;
			}
			baseNames.set(i, line);
		}

		List<String> suffixes = (customSuffixes == null || customSuffixes.isEmpty()) ? List.of("") : customSuffixes;

		for (String suffix : suffixes) {
			String normalizedSuffix = suffix == null ? "" : suffix;
			for (String baseName : baseNames) {
				list.add(baseName + " " + normalizedSuffix);
			}
		}

		if (TaobaoSkuNameBuildingType.CREAM_GLUE_EDITING.equals(workType)) {
			list.addFirst("自选30个 下单备注 或随机发货");
			list.addFirst("自选20个 下单备注 或随机发货");
			list.addFirst("自选10个 下单备注 或随机发货");
		}

		System.out.println(list);
	}

	private static boolean hadMove() {
		Point currentPoint = MouseInfo.getPointerInfo().getLocation();
		if (lastMousePoint == null) {
			lastMousePoint = currentPoint;
			return false;
		}
		boolean moved = !currentPoint.equals(lastMousePoint);
		if (moved) {
			lastMousePoint = currentPoint;
		}
		return moved;
	}

	private static void copying() throws InterruptedException {
		try {
			// 创建 Robot 实例
			robot = new Robot();
			System.out.println("脚本已启动，等待 3 秒以便你切换到目标窗口...");
			robot.delay(3000); // 延迟 3 秒，留出时间让你把光标放到输入框

			// 3秒倒计时结束后，把当前位置设为基准点
			lastMousePoint = MouseInfo.getPointerInfo().getLocation();

			for (int i = startIndex; i < list.size(); i++) {
				if (hadMove()) {
					System.out.println("Had moved, return");
					return;
				}

				System.out.println((i + 1) + "/" + list.size());

				if (workType == TaobaoSkuNameBuildingType.BEAD_CREATING
						|| workType == TaobaoSkuNameBuildingType.BEAD_EDITING) {
					beadMode(list.get(i));
				} else if (workType == TaobaoSkuNameBuildingType.CREAM_GLUE_EDITING) {
					boolean isFirst = i == 0;
					creamGluedMode(list.get(i), isFirst);
				}
			}

			System.out.println("操作完成！");

		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private static void beadMode(String skuname) {
		stringSelection = new StringSelection(skuname);
		clipboard.setContents(stringSelection, null);
		System.out.println("成功将文本放入剪贴板：" + skuname);
		robot.keyPress(KeyEvent.VK_CONTROL);
		robot.keyPress(KeyEvent.VK_V);
		robot.delay(delay); // 每次点击之间稍微停顿 200 毫秒，防止速度过快系统反应不过来
		robot.keyRelease(KeyEvent.VK_V);
		robot.keyRelease(KeyEvent.VK_CONTROL);
		robot.delay(delay);

		// 循环按 4 次 TAB 键
		for (int tabCounting = 0; tabCounting < 4; tabCounting++) {
			robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
			robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
			robot.delay(delay);
		}

		if (workType == TaobaoSkuNameBuildingType.BEAD_CREATING) {
			System.out.println("create mode");
			robot.keyPress(KeyEvent.VK_SPACE);
			robot.keyRelease(KeyEvent.VK_SPACE);
			robot.delay(delay);

			robot.keyPress(KeyEvent.VK_SHIFT); // 按下 SHIFT 键
			robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
			robot.delay(delay);
			robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
			robot.delay(delay);
			robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
			robot.delay(delay);
			robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
			robot.keyRelease(KeyEvent.VK_SHIFT);
		} else {
			System.out.println("edit mode");
		}
	}

	private static void creamGluedMode(String skuname, boolean isFirst) {
		stringSelection = new StringSelection(skuname);
		clipboard.setContents(stringSelection, null);
		System.out.println("成功将文本放入剪贴板：" + skuname);
		robot.keyPress(KeyEvent.VK_CONTROL);
		robot.keyPress(KeyEvent.VK_V);
		robot.delay(delay); // 每次点击之间稍微停顿 200 毫秒，防止速度过快系统反应不过来
		robot.keyRelease(KeyEvent.VK_V);
		robot.keyRelease(KeyEvent.VK_CONTROL);
		robot.delay(delay);

		robot.keyPress(KeyEvent.VK_SHIFT); // 按下 SHIFT 键
		robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
		robot.delay(delay);
		robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
		robot.keyRelease(KeyEvent.VK_SHIFT);// 释放 SHIFT 键
		robot.delay(delay);

		// 第一个SKU要多按一次tab
		if (isFirst) {
			robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
			robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
			robot.delay(delay);
		}
		// 循环按 3 次 TAB 键
		for (int tabCounting = 0; tabCounting < 3; tabCounting++) {
			robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
			robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
			robot.delay(delay);
		}

		robot.keyPress(KeyEvent.VK_SPACE);
		robot.keyRelease(KeyEvent.VK_SPACE);
		robot.delay(delay);

		robot.keyPress(KeyEvent.VK_SHIFT); // 按下 SHIFT 键
		robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
		robot.delay(delay);
		robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
		robot.delay(delay);
//		robot.keyPress(KeyEvent.VK_TAB); // 按下 TAB 键
//		robot.delay(delay);
//		robot.keyRelease(KeyEvent.VK_TAB); // 释放 TAB 键
//		robot.delay(delay);
		robot.keyRelease(KeyEvent.VK_SHIFT);// 释放 SHIFT 键
		robot.delay(delay);

	}

	private static String removeCommonAffixOrSubstring(List<String> items) {
		if (items == null || items.isEmpty()) {
			return "";
		}
		if (items.size() == 1) {
			return items.get(0);
		}

		// 1. 计算所有元素的最长公共前缀（LCP）
		String prefix = items.get(0);
		for (int i = 1; i < items.size(); i++) {
			prefix = commonPrefix(prefix, items.get(i));
			if (prefix.isEmpty()) {
				break;
			}
		}

		// 2. 在去掉前缀后的剩余部分中，计算最长公共后缀（LCSuffix）
		List<String> withoutPrefix = new ArrayList<>(items.size());
		for (String s : items) {
			withoutPrefix.add(s.substring(prefix.length()));
		}

		String suffix = withoutPrefix.get(0);
		for (int i = 1; i < withoutPrefix.size(); i++) {
			suffix = commonSuffix(suffix, withoutPrefix.get(i));
			if (suffix.isEmpty()) {
				break;
			}
		}

		// 如果存在公共前缀或公共后缀，则去除它们（保留至少 1 个字符避免全空）
		if (!prefix.isEmpty() || !suffix.isEmpty()) {
			boolean allWouldBeEmpty = true;
			for (String rem : withoutPrefix) {
				int end = rem.length() - suffix.length();
				if (end > 0) {
					allWouldBeEmpty = false;
					break;
				}
			}
			if (!allWouldBeEmpty) {
				for (int i = 0; i < items.size(); i++) {
					String rem = withoutPrefix.get(i);
					int end = Math.max(0, rem.length() - suffix.length());
					items.set(i, rem.substring(0, end));
				}
				return "已去除公共前后缀 -> 前缀: \"" + prefix + "\", 后缀: \"" + suffix + "\"";
			}
		}

		// 3. 若无明显公共前后缀，尝试查找所有元素共有的最长连续子串并移除首次出现位置
		String commonSub = longestCommonSubstring(items);
		if (!commonSub.isEmpty()) {
			boolean anyNonEmptyAfterRemove = false;
			List<String> replaced = new ArrayList<>(items.size());
			for (String s : items) {
				String next = s.replaceFirst(java.util.regex.Pattern.quote(commonSub), "");
				if (!next.trim().isEmpty()) {
					anyNonEmptyAfterRemove = true;
				}
				replaced.add(next);
			}
			if (anyNonEmptyAfterRemove) {
				for (int i = 0; i < items.size(); i++) {
					items.set(i, replaced.get(i));
				}
				return "已去除公共子串 -> \"" + commonSub + "\"";
			}
		}

		return "未找到可安全移除的共有重复字符";
	}

	private static String commonPrefix(String a, String b) {
		int len = Math.min(a.length(), b.length());
		int i = 0;
		while (i < len && a.charAt(i) == b.charAt(i)) {
			i++;
		}
		return a.substring(0, i);
	}

	private static String commonSuffix(String a, String b) {
		int lenA = a.length();
		int lenB = b.length();
		int minLen = Math.min(lenA, lenB);
		int i = 0;
		while (i < minLen && a.charAt(lenA - 1 - i) == b.charAt(lenB - 1 - i)) {
			i++;
		}
		return a.substring(lenA - i);
	}

	private static String longestCommonSubstring(List<String> items) {
		String base = items.get(0);
		String best = "";
		for (int start = 0; start < base.length(); start++) {
			for (int end = start + 1; end <= base.length(); end++) {
				String sub = base.substring(start, end);
				if (sub.length() <= best.length()) {
					continue;
				}
				boolean inAll = true;
				for (int i = 1; i < items.size(); i++) {
					if (!items.get(i).contains(sub)) {
						inAll = false;
						break;
					}
				}
				if (inAll) {
					best = sub;
				}
			}
		}
		return best;
	}
}
