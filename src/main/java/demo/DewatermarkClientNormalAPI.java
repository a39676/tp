package demo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class DewatermarkClientNormalAPI {

	private static final String ENDPOINT = "https://platform.dewatermark.ai/api/object_removal/v3/erase_watermark";
	private final String apiKey;
	private final HttpClient httpClient;

	public DewatermarkClientNormalAPI(String apiKey) {
		this.apiKey = apiKey;
		this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
	}

	/**
	 * 调用去水印接口并将 Base64 结果解码保存为图片文件
	 *
	 * @param inputImagePath  输入图片路径（建议 JPEG）
	 * @param outputImagePath 输出图片保存路径
	 * @param removeText      是否启用文字水印增强清理
	 * @param predictMode     预测模式，例如 "4.0"、"3.0" 或 "old"
	 */
	public void eraseWatermark(Path inputImagePath, Path outputImagePath, boolean removeText, String predictMode)
			throws IOException, InterruptedException {

		String boundary = "----JavaBoundary" + UUID.randomUUID().toString().replace("-", "");

		Map<String, String> textFields = new LinkedHashMap<>();
		textFields.put("remove_text", String.valueOf(removeText));
		if (predictMode != null && !predictMode.isBlank()) {
			textFields.put("predict_mode", predictMode);
		}

		byte[] multipartBody = buildMultipartBody(boundary, textFields, "original_preview_image", inputImagePath);

		HttpRequest request = HttpRequest.newBuilder().uri(URI.create(ENDPOINT)).header("X-API-KEY", apiKey)
				.header("Content-Type", "multipart/form-data; boundary=" + boundary).timeout(Duration.ofSeconds(60))
				.POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody)).build();

		HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			throw new IOException("API 请求失败，HTTP 状态码: " + response.statusCode() + "，响应内容: " + response.body());
		}

		// 生产环境建议使用 Jackson / Gson 解析 JSON: edited_image.image
		String base64Image = extractBase64Image(response.body());
		if (base64Image == null || base64Image.isBlank()) {
			throw new IOException("未在响应中找到 edited_image.image 字段，原始响应: " + response.body());
		}

		// 兼容可能带有的 data:image/...;base64, 前缀
		int commaIdx = base64Image.indexOf(',');
		if (commaIdx != -1) {
			base64Image = base64Image.substring(commaIdx + 1);
		}

		byte[] decodedBytes = Base64.getDecoder().decode(base64Image.trim());
		if (outputImagePath.getParent() != null) {
			Files.createDirectories(outputImagePath.getParent());
		}
		Files.write(outputImagePath, decodedBytes);
	}

	/**
	 * 扫描指定目录及其 1 层子文件夹中的 .jpg / .png 图片，输出到 <targetDir>/output
	 */
	public void processDirectory(Path targetDir, boolean removeText, String predictMode) throws IOException {
		if (!Files.isDirectory(targetDir)) {
			throw new IOException("指定路径不是有效目录: " + targetDir.toAbsolutePath());
		}

		Path outputRoot = targetDir.resolve("output").normalize();
		Files.createDirectories(outputRoot);

		List<Path> images;
		// maxDepth = 2：根目录(0) -> 1层子文件夹(1) -> 子文件夹内文件(2)
		try (Stream<Path> walk = Files.walk(targetDir, 2, FileVisitOption.FOLLOW_LINKS)) {
			images = walk.filter(Files::isRegularFile).filter(path -> !path.normalize().startsWith(outputRoot))
					.filter(this::isJpgOrPng).sorted(Comparator.comparing(Path::toString)).toList();
		}

		System.out.println("共找到 " + images.size() + " 张待处理图片，输出目录: " + outputRoot.toAbsolutePath());

		int successCount = 0;
		int skippedCount = 0;
		int failCount = 0;

		for (Path inputImage : images) {
			Path relativePath = targetDir.relativize(inputImage);
			Path outputImage = outputRoot.resolve(relativePath);

			if (Files.exists(outputImage)) {
				System.out.println("[跳过，已存在] " + relativePath);
				skippedCount++;
				continue;
			}

			try {
				eraseWatermark(inputImage, outputImage, removeText, predictMode);
				System.out.println("[完成] " + relativePath + " -> " + outputImage.toAbsolutePath());
				successCount++;
			} catch (Exception e) {
				System.err.println("[失败] " + relativePath + " : " + e.getMessage());
				failCount++;
			}
		}

		System.out.printf("处理结束：成功 %d 张，跳过 %d 张，失败 %d 张。%n", successCount, skippedCount, failCount);
	}

	private boolean isJpgOrPng(Path path) {
		String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);
		return fileName.endsWith(".jpg") || fileName.endsWith(".png");
	}

	private byte[] buildMultipartBody(String boundary, Map<String, String> textFields, String fileFieldName,
			Path filePath) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		String crlf = "\r\n";

		for (Map.Entry<String, String> entry : textFields.entrySet()) {
			out.write(("--" + boundary + crlf).getBytes(StandardCharsets.UTF_8));
			out.write(("Content-Disposition: form-data; name=\"" + entry.getKey() + "\"" + crlf + crlf)
					.getBytes(StandardCharsets.UTF_8));
			out.write((entry.getValue() + crlf).getBytes(StandardCharsets.UTF_8));
		}

		String fileName = filePath.getFileName().toString();
		String mimeType = Files.probeContentType(filePath);
		if (mimeType == null) {
			mimeType = "image/jpeg";
		}

		out.write(("--" + boundary + crlf).getBytes(StandardCharsets.UTF_8));
		out.write(
				("Content-Disposition: form-data; name=\"" + fileFieldName + "\"; filename=\"" + fileName + "\"" + crlf)
						.getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Type: " + mimeType + crlf + crlf).getBytes(StandardCharsets.UTF_8));
		out.write(Files.readAllBytes(filePath));
		out.write(crlf.getBytes(StandardCharsets.UTF_8));

		out.write(("--" + boundary + "--" + crlf).getBytes(StandardCharsets.UTF_8));
		return out.toByteArray();
	}

	/**
	 * 简易提取 JSON 中的 "image" 字段（建议替换为 Jackson / Gson 等标准 JSON 库）
	 */
	private String extractBase64Image(String jsonBody) {
		Pattern pattern = Pattern.compile("\"image\"\\s*:\\s*\"([^\"]+)\"");
		Matcher matcher = pattern.matcher(jsonBody);
		return matcher.find() ? matcher.group(1) : null;
	}

	public static void main(String[] args) {
		String apiKey = System.getenv("DEWATERMARK_API_KEY");
		if (apiKey == null || apiKey.isBlank()) {
			apiKey = "ef8f2ce666074ad5460292c0b5cdcc9a0d3fce3aaa49fc3a38512c1b09d9e75d";
		}

		Path targetDir = Path.of("C:\\Users\\daven\\tmp\\超优1.5mm露金玻璃米珠手工diy串珠手链项链流苏梭编散珠饰品配件");
		if (args != null && args.length > 0 && !args[0].isBlank()) {
			targetDir = Path.of(args[0]);
		}

		DewatermarkClientNormalAPI client = new DewatermarkClientNormalAPI(apiKey);
		try {
			client.processDirectory(targetDir, false, "3.0");
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}