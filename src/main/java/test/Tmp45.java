package test;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Tmp45 {
	public static String toUnicode(String input) {
		StringBuilder sb = new StringBuilder(input.length() * 6);
		for (int i = 0; i < input.length(); i++) {
			char c = input.charAt(i);
			// 如只需转码非 ASCII 字符（如中文），可改为: if (c > 127) { ... } else { sb.append(c); }
			sb.append(String.format("\\u%04x", (int) c));
		}
		return sb.toString();
	}

	public static void convertFile(Path inputPath, Path outputPath) throws IOException {
		try (BufferedReader reader = Files.newBufferedReader(inputPath, StandardCharsets.UTF_8);
				BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
			String line;
			boolean firstLine = true;
			while ((line = reader.readLine()) != null) {
				if (!firstLine) {
					writer.newLine();
				}
				writer.write(toUnicode(line));
				firstLine = false;
			}
		}
	}

	public static void main(String[] args) throws IOException {
		convertFile(Paths.get("C:/Users/daven/auxiliary/vpsBackup/pNoteBackup"), Paths.get("C:/Users/daven/auxiliary/vpsBackup/pNoteBackup.output"));
	}
}
