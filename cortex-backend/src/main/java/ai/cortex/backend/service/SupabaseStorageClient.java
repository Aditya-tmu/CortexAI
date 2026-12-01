package ai.cortex.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.UUID;

/**
 * Persists raw uploaded files to Supabase Storage via the Storage REST API.
 */
@Service
public class SupabaseStorageClient {

    private static final Logger log = LoggerFactory.getLogger(SupabaseStorageClient.class);
    private static final Duration API_TIMEOUT = Duration.ofSeconds(30);

    private final WebClient.Builder webClientBuilder;
    private final String supabaseUrl;
    private final String serviceRoleKey;
    private final String storageBucket;

    public SupabaseStorageClient(
            WebClient.Builder webClientBuilder,
            @Value("${supabase.url:}") String supabaseUrl,
            @Value("${supabase.service-role-key:}") String serviceRoleKey,
            @Value("${supabase.storage-bucket:cortex-uploads}") String storageBucket) {
        this.webClientBuilder = webClientBuilder;
        this.supabaseUrl = trimTrailingSlash(supabaseUrl);
        this.serviceRoleKey = serviceRoleKey;
        this.storageBucket = storageBucket;
    }

    public String upload(UUID userId, String originalFilename, String contentType, byte[] bytes) {
        if (!isConfigured()) {
            log.warn("Supabase Storage is not fully configured (missing url or service-role-key); skipping raw upload");
            return null;
        }

        String safeFilename = sanitizeFilename(originalFilename);
        String objectPath = userId + "/" + UUID.randomUUID() + "_" + safeFilename;
        MediaType mediaType = parseMediaTypeOrDefault(contentType);

        webClientBuilder.baseUrl(supabaseUrl).build()
                .post()
                .uri("/storage/v1/object/" + storageBucket + "/" + objectPath)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
                .header("apikey", serviceRoleKey)
                .header("x-upsert", "true")
                .contentType(mediaType)
                .bodyValue(bytes)
                .retrieve()
                .toBodilessEntity()
                .block(API_TIMEOUT);

        return storageBucket + "/" + objectPath;
    }

    boolean isConfigured() {
        return supabaseUrl != null && !supabaseUrl.isBlank() && !supabaseUrl.contains("your-project-ref")
                && serviceRoleKey != null && !serviceRoleKey.isBlank() && !serviceRoleKey.startsWith("your-");
    }

    private static String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "upload.bin";
        }
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static MediaType parseMediaTypeOrDefault(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (Exception ex) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
