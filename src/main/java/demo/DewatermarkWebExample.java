package demo;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import javax.imageio.ImageIO;

public class DewatermarkWebExample {

	private static String inputFolderStr = System.getProperty("user.home") + "/tmp" + "/"
			+ "超优国产仿捷克2mm仿玉冰种米珠手工DIY串珠流苏手链散珠饰品配件";
	private static String outputFolderStr = inputFolderStr + "/output";
	private static String url = "https://api.dewatermark.ai/api/object_removal/v5/erase_watermark";
	private static String boundary = "----geckoformboundary" + UUID.randomUUID().toString().replace("-", "");
	private static String authorization = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJpZ25vcmUiLCJwbGF0Zm9ybSI6IndlYiIsImlzX3BybyI6ZmFsc2UsImV4cCI6MTc5ODAxMTg1MX0.sBr2FwLA4y4v2H6dKnuR45dDDXh0EbBvFu0Zk4UQGXg";
	private static String xFirebaseToken = "eyJhbGciOiJSUzI1NiIsImtpZCI6IjgxODA1ZTc2ZmQ1ZmEyZmQ5MWMyYmIzOWU0YjdlZjA1NDY5YmRkY2UiLCJ0eXAiOiJKV1QifQ.eyJpc3MiOiJodHRwczovL3NlY3VyZXRva2VuLmdvb2dsZS5jb20vZGV3YXRlcm1hcmstYmU5OTEiLCJhdWQiOiJkZXdhdGVybWFyay1iZTk5MSIsImF1dGhfdGltZSI6MTc4MTc3ODQ2NSwidXNlcl9pZCI6IldGM09FcFF3a1ZVNUptU1pZYllTQlQ0dm53ZTIiLCJzdWIiOiJXRjNPRXBRd2tWVTVKbVNaWWJZU0JUNHZud2UyIiwiaWF0IjoxNzk4MDEwNjcwLCJleHAiOjE3OTgwMTQyNzAsImVtYWlsIjoiYXJrXzFAemhhbmczLnh5eiIsImVtYWlsX3ZlcmlmaWVkIjp0cnVlLCJmaXJlYmFzZSI6eyJpZGVudGl0aWVzIjp7ImVtYWlsIjpbImFya18xQHpoYW5nMy54eXoiXX0sInNpZ25faW5fcHJvdmlkZXIiOiJwYXNzd29yZCJ9fQ.VeXIsviNZPKXUmlejKOI8fVbdMtAZKfGJXKeWGlMVDjJmoRSe2ykNWDIm2a3iPR9bkEzwNQXtk6vtC7bu9Rh2bjY_g8QuechU0dC90ShExtwuoL-w05myXHFkuJFj2pCb7JzAUhjC3Q6d2sSXGvlUQBr2-zLiQnSj_KCyEIzuSZ32ASUcuVdMdUp-zYWe1xyUjaLcY-cFdKu_60vRKc4cluCKgBEpWnL9aSlR113Q1JuHOcPZ_x9nyQrLFKvq44eJOPPylKReepsLCOV7qc-63eNKerYg-Atsuq_z7XHFy2SBK_Q3dHi2EYAarlhelBA9zr8o3_zVGq2olX37CknJA";

	public static void main(String[] args) {
		File inputFolder = new File(inputFolderStr);
		File[] fileList = inputFolder.listFiles();
		for (int i = 0; i < fileList.length; i++) {
			File file = fileList[i];
			if (!file.isFile() || !file.getName().endsWith("jpg")) {
				continue;
			}
			try {
				dewatermark(fileList[i].getName());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}

	public static void dewatermark(String inputFileName) throws Exception {
		Path inputImagePath = Path.of(inputFolderStr + "/" + inputFileName);
		System.out.println(inputImagePath);
		File outputFolder = new File(outputFolderStr);
		if (!outputFolder.exists()) {
			outputFolder.mkdirs();
		}
		Path outputImagePath = Path.of(outputFolderStr + "/" + inputFileName);

		byte[] pngBytes = convertToPngBytes(inputImagePath);
		byte[] bodyBytes = buildMultipartBody("image.png", pngBytes, boundary, "2", "3.0");

		HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

		HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).timeout(Duration.ofSeconds(60))
				.header("Accept", "application/json, image/*, */*").header("Accept-Encoding", "gzip, deflate, br, zstd")
				.header("Accept-Language", "en-US,en;q=0.9").header("Authorization", authorization)
				.header("Content-Type", "multipart/form-data; boundary=" + boundary)
				.header("Origin", "https://dewatermark.ai").header("Referer", "https://dewatermark.ai/")
				.header("Sec-Fetch-Dest", "empty").header("Sec-Fetch-Mode", "cors")
				.header("Sec-Fetch-Site", "same-site")
				.header("User-Agent",
						"Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:161.0) Gecko/20100101 Firefox/161.0")
				.header("X-API-MODE", "CREDIT").header("X-FIREBASE-TOKEN", xFirebaseToken)
				.header("X-SERVICE", "REMOVE_WATERMARK").POST(HttpRequest.BodyPublishers.ofByteArray(bodyBytes))
				.build();

		HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
		System.out.println("Status: " + response.statusCode());

		byte[] responseBytes = decodeIfGzip(response);
		String contentType = response.headers().firstValue("Content-Type").orElse("").toLowerCase(Locale.ROOT);

		if (response.statusCode() >= 200 && response.statusCode() < 300 && !contentType.contains("application/json")) {
			Path outputDir = resolveOutputDir(inputImagePath);
			Files.createDirectories(outputDir);
			String outFileName = buildOutputFileName(outputImagePath, contentType);
			Path outputPath = outputDir.resolve(outFileName);
			Files.write(outputImagePath, responseBytes);
			System.out.println("Saved image to: " + outputPath.toAbsolutePath());
		} else {
//			System.out.println("Response Body: " + new String(responseBytes, StandardCharsets.UTF_8));
			String jsonStr = new String(responseBytes, StandardCharsets.UTF_8);

			// 匹配 {"edited_image":{"image":"..."}} 中的 Base64 值
			Matcher m = Pattern.compile("\"edited_image\"\\s*:\\s*\\{\\s*\"image\"\\s*:\\s*\"([^\"]+)\"")
					.matcher(jsonStr);
			if (m.find()) {
				String rawBase64 = m.group(1);
				String cleanBase64 = rawBase64.contains(",") ? rawBase64.substring(rawBase64.indexOf(',') + 1)
						: rawBase64;
				byte[] imageBytes = Base64.getDecoder().decode(cleanBase64.replaceAll("\\s+", ""));

				// 根据 Base64 开头简单判断后缀（/9j/ 为 JPEG，iVBOR 为 PNG）
				String ext = cleanBase64.startsWith("iVBOR") ? ".png" : ".jpg";

				Path outputDir = resolveOutputDir(inputImagePath);
				Files.createDirectories(outputDir);

				String rawName = inputImagePath.getFileName().toString();
				int dotIdx = rawName.lastIndexOf('.');
				String baseName = dotIdx > 0 ? rawName.substring(0, dotIdx) : rawName;

				Path finalOutputPath = outputDir.resolve(baseName + ext);
				Files.write(finalOutputPath, imageBytes);
				System.out.println("Saved image to: " + finalOutputPath.toAbsolutePath());
			} else {
				System.out.println("未能从 JSON 中提取 edited_image.image，响应长度: " + jsonStr.length());
			}
		}
	}

	private static Path resolveOutputDir(Path imagePath) {
		Path parent = imagePath.toAbsolutePath().getParent();
		return (parent != null ? parent : Path.of(".")).resolve("dewatermark");
	}

	private static String buildOutputFileName(Path sourcePath, String contentType) {
		String rawName = sourcePath.getFileName().toString();
		int dotIdx = rawName.lastIndexOf('.');
		String baseName = dotIdx > 0 ? rawName.substring(0, dotIdx) : rawName;
		String ext = contentType.contains("jpeg") || contentType.contains("jpg") ? ".jpg" : ".png";
		return baseName + ext;
	}

	private static byte[] decodeIfGzip(HttpResponse<byte[]> response) throws IOException {
		String encoding = response.headers().firstValue("Content-Encoding").orElse("").toLowerCase(Locale.ROOT);
		byte[] raw = response.body();
		if (encoding.contains("gzip")) {
			try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(raw));
					ByteArrayOutputStream out = new ByteArrayOutputStream()) {
				in.transferTo(out);
				return out.toByteArray();
			}
		}
		return raw;
	}

	private static byte[] convertToPngBytes(Path sourceImagePath) throws IOException {
		BufferedImage image = ImageIO.read(sourceImagePath.toFile());
		if (image == null) {
			throw new IOException("无法识别或读取图片格式: " + sourceImagePath);
		}
		ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
		if (!ImageIO.write(image, "png", pngOut)) {
			throw new IOException("PNG 编码器不可用");
		}
		return pngOut.toByteArray();
	}

	private static byte[] buildMultipartBody(String fileName, byte[] pngBytes, String boundary, String zoomFactor,
			String predictMode) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		String crlf = "\r\n";

		// 1. original_preview_image 文件段（已转为 PNG）
		out.write(("--" + boundary + crlf).getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Disposition: form-data; name=\"original_preview_image\"; filename=\"" + fileName + "\""
				+ crlf).getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Type: image/png" + crlf + crlf).getBytes(StandardCharsets.UTF_8));
		out.write(pngBytes);
		out.write(crlf.getBytes(StandardCharsets.UTF_8));

		// 2. zoom_factor 字段
		writeFormField(out, boundary, "zoom_factor", zoomFactor, crlf);

		// 3. predict_mode 字段
		writeFormField(out, boundary, "predict_mode", predictMode, crlf);

		// 结束边界
		out.write(("--" + boundary + "--" + crlf).getBytes(StandardCharsets.UTF_8));
		return out.toByteArray();
	}

	private static void writeFormField(ByteArrayOutputStream out, String boundary, String name, String value,
			String crlf) throws IOException {
		out.write(("--" + boundary + crlf).getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Disposition: form-data; name=\"" + name + "\"" + crlf + crlf)
				.getBytes(StandardCharsets.UTF_8));
		out.write((value + crlf).getBytes(StandardCharsets.UTF_8));
	}
}