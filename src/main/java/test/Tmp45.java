package test;

import demo.config.customComponent.SnowFlake;

public class Tmp45 {

	public static void main(String[] args) {
		SnowFlake sf = new SnowFlake();
		for (int i = 0; i < 10; i++) {
			System.out.println(sf.getNextId());
		}
	}
}
