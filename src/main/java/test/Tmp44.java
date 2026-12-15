package test;

import java.util.concurrent.ThreadLocalRandom;

public class Tmp44 {

	public static void printShuffled(String str) {
		if (str == null || str.isEmpty()) {
			System.out.println(str);
			return;
		}

		char[] chars = str.toCharArray();
		ThreadLocalRandom random = ThreadLocalRandom.current();

		// 从后向前遍历，随机与 [0, i] 范围内的下标交换
		for (int i = chars.length - 1; i > 0; i--) {
			int j = random.nextInt(i + 1);
			char temp = chars[i];
			chars[i] = chars[j];
			chars[j] = temp;
		}

		System.out.println(new String(chars));
	}

	public static void main(String[] args) {
		printShuffled("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789");
	}
}
