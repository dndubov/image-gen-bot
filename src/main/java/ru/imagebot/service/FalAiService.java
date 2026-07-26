package ru.imagebot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class
FalAiService {

    @Value("${fal.api.key}")
    private String apiKey;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    // text-to-image
    private static final String TXT2IMG_MODEL = "https://queue.fal.run/fal-ai/flux/schnell";
    // image-to-image editing
    private static final String IMG2IMG_MODEL = "https://queue.fal.run/fal-ai/nano-banana-pro/edit";

    // For Telegram bot — returns bytes
    public byte[] generateImage(String prompt) throws IOException, InterruptedException {
        return downloadBytes(generateTextUrl(prompt));
    }

    public byte[] editImage(byte[] imageBytes, String prompt) throws IOException, InterruptedException {
        return downloadBytes(generateImageUrl(prompt, imageBytes));
    }

    // For Mini App — returns fal.ai CDN URL directly
    public String generateTextUrl(String prompt) throws IOException, InterruptedException {
        SubmitResult submit = submitRequest(TXT2IMG_MODEL, Map.of("prompt", prompt));
        log.info("fal.ai submitted to {}: {}", TXT2IMG_MODEL, submit.requestId);
        return pollForImageUrl(submit);
    }

    public String generateImageUrl(String prompt, byte[] imageBytes) throws IOException, InterruptedException {
        String base64Data = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(imageBytes);
        SubmitResult submit = submitRequest(IMG2IMG_MODEL, Map.of("prompt", prompt, "image_urls", List.of(base64Data)));
        log.info("fal.ai submitted to {}: {}", IMG2IMG_MODEL, submit.requestId);
        return pollForImageUrl(submit);
    }

    public byte[] downloadBytes(String url) throws IOException {
        Request request = new Request.Builder().url(url).build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) throw new IOException("Download failed: " + response.code());
            return response.body().bytes();
        }
    }

    private SubmitResult submitRequest(String queueUrl, Map<String, Object> body) throws IOException {
        String json = objectMapper.writeValueAsString(body);
        Request request = new Request.Builder()
                .url(queueUrl)
                .addHeader("Authorization", "Key " + apiKey)
                .post(RequestBody.create(json, MediaType.parse("application/json")))
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            String respBody = response.body() != null ? response.body().string() : "";
            log.info("fal.ai submit HTTP {}: {}", response.code(), respBody);
            if (!response.isSuccessful()) {
                throw new IOException("fal.ai submit failed: " + response.code() + " " + respBody);
            }
            JsonNode node = objectMapper.readTree(respBody);
            String requestId = node.get("request_id").asText();
            String statusUrl = node.has("status_url") ? node.get("status_url").asText()
                    : queueUrl + "/requests/" + requestId + "/status";
            String responseUrl = node.has("response_url") ? node.get("response_url").asText()
                    : queueUrl + "/requests/" + requestId;
            return new SubmitResult(requestId, statusUrl, responseUrl);
        }
    }

    private String pollForImageUrl(SubmitResult submit) throws IOException, InterruptedException {
        for (int i = 0; i < 60; i++) {
            Thread.sleep(3000);

            Request statusReq = new Request.Builder()
                    .url(submit.statusUrl)
                    .addHeader("Authorization", "Key " + apiKey)
                    .get()
                    .build();
            try (Response statusResp = httpClient.newCall(statusReq).execute()) {
                String statusBody = statusResp.body() != null ? statusResp.body().string() : "";
                log.info("fal.ai status HTTP {} [{}]: {}", statusResp.code(), submit.requestId, statusBody);

                if (statusBody.isEmpty()) continue;

                JsonNode node = objectMapper.readTree(statusBody);
                JsonNode statusNode = node.get("status");
                if (statusNode == null) continue;
                String status = statusNode.asText();
                if ("FAILED".equals(status)) throw new IOException("fal.ai FAILED: " + statusBody);
                if (!"COMPLETED".equals(status)) continue;
            }

            // COMPLETED — fetch result
            Request resultReq = new Request.Builder()
                    .url(submit.responseUrl)
                    .addHeader("Authorization", "Key " + apiKey)
                    .get()
                    .build();
            try (Response resultResp = httpClient.newCall(resultReq).execute()) {
                String resultBody = resultResp.body() != null ? resultResp.body().string() : "";
                log.info("fal.ai result HTTP {} [{}]: {}", resultResp.code(), submit.requestId, resultBody);

                if (!resultResp.isSuccessful() || resultBody.isEmpty()) {
                    throw new IOException("fal.ai result error " + resultResp.code() + ": " + resultBody);
                }

                JsonNode result = objectMapper.readTree(resultBody);
                if (result.has("images") && result.get("images").size() > 0) {
                    return result.get("images").get(0).get("url").asText();
                }
                if (result.has("image")) {
                    return result.get("image").get("url").asText();
                }
                throw new IOException("No image in fal.ai response: " + resultBody);
            }
        }
        throw new IOException("fal.ai timeout after 3 minutes");
    }

    private record SubmitResult(String requestId, String statusUrl, String responseUrl) {}
}
