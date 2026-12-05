package taobao.service.old;

import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;

public class FindChrome {

	public static void findAndMax() throws Exception {
		boolean running = ProcessHandle.allProcesses()
				.anyMatch(p -> p.info().command().map(cmd -> cmd.toLowerCase().endsWith("chrome.exe")).orElse(false));

		if (!running) {
			System.out.println("未找到 Chrome 进程");
			return;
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
