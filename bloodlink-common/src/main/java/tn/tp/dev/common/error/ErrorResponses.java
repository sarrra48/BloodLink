package tn.tp.dev.common.error;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Error body of section 13.2: timestamp, status, error, message, path (+ fieldErrors). */
public final class ErrorResponses {

    private ErrorResponses() {}

    public static Map<String, Object> body(HttpStatus status, String message, String path,
                                           List<Map<String, String>> fieldErrors) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("timestamp", Instant.now().toString());
        m.put("status", status.value());
        m.put("error", status.getReasonPhrase());
        m.put("message", message);
        m.put("path", path);
        if (fieldErrors != null && !fieldErrors.isEmpty()) {
            m.put("fieldErrors", fieldErrors);
        }
        return m;
    }

    /** Used by the JWT filter and the security handlers (no controller involved). */
    public static void write(HttpServletRequest req, HttpServletResponse res,
                             HttpStatus status, String message) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String json = "{\"timestamp\":\"" + Instant.now() + "\","
                + "\"status\":" + status.value() + ","
                + "\"error\":\"" + esc(status.getReasonPhrase()) + "\","
                + "\"message\":\"" + esc(message) + "\","
                + "\"path\":\"" + esc(req.getRequestURI()) + "\"}";
        res.getWriter().write(json);
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", " ").replace("\r", " ");
    }
}
