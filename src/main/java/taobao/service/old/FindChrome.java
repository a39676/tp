package taobao.service.old;

import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FindChrome {

	private static final List<Path> COMMON_CHROME_PATHS = List.of(
			Path.of(System.getenv("ProgramFiles"), "Google\\Chrome\\Application\\chrome.exe"),
			Path.of(System.getenv("ProgramFiles(x86)"), "Google\\Chrome\\Application\\chrome.exe"),
			Path.of(System.getenv("LOCALAPPDATA"), "Google\\Chrome\\Application\\chrome.exe")
	);

	public static boolean isChromeRunning() {
		return ProcessHandle.allProcesses()
				.anyMatch(p -> p.info().command()
						.map(cmd -> cmd.toLowerCase().endsWith("chrome.exe"))
						.orElse(false));
	}

	private static void startChrome() throws IOException {
		for (Path candidate : COMMON_CHROME_PATHS) {
			if (candidate != null && Files.isRegularFile(candidate)) {
				new ProcessBuilder(candidate.toString()).start();
				return;
			}
		}
		// 若不在常见默认路径，回退到系统 PATH / 默认关联启动
		new ProcessBuilder("cmd", "/c", "start", "", "chrome").start();
	}

	public static void findAndMax() throws Exception {
		if (!isChromeRunning()) {
			System.out.println("未找到 Chrome 进程，正在启动 Chrome...");
			startChrome();

			// 等待约 10 秒，让 Chrome 完成冷启动与窗口初始化
			Thread.sleep(10_000);

			if (!isChromeRunning()) {
				System.out.println("等待 10 秒后仍未检测到 Chrome 进程，请检查安装路径");
				return;
			}
		}

		// 1. 用临时 VBS 激活 Chrome 窗口到前台
		Path vbs = Files.createTempFile("activate_chrome", ".vbs");
		Files.writeString(vbs, """
				Set WshShell = WScript.CreateObject("WScript.Shell")
				WshShell.AppActivate "Google Chrome"
				""");
		new ProcessBuilder("wscript", vbs.toAbsolutePath().toString()).start().waitFor();
		Files.deleteIfExists(vbs);

		Thread.sleep(200);

		// 2. 发送 Alt + Space + X 最大化当前活动窗口
		Robot robot = new Robot();
		robot.keyPress(KeyEvent.VK_ALT);
		robot.keyPress(KeyEvent.VK_SPACE);
		robot.keyRelease(KeyEvent.VK_SPACE);
		robot.keyRelease(KeyEvent.VK_ALT);

		Thread.sleep(100);
		robot.keyPress(KeyEvent.VK_X);
		robot.keyRelease(KeyEvent.VK_X);
	}
}