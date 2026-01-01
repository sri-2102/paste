package com.pastebin.controller;

import com.pastebin.dto.*;
import com.pastebin.entity.Paste;
import com.pastebin.service.PasteService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@CrossOrigin(origins = "*")
public class PasteController {
    
    private final PasteService pasteService;
    
    public PasteController(PasteService pasteService) {
        this.pasteService = pasteService;
    }
    
    @GetMapping("/api/healthz")
    public ResponseEntity<HealthResponse> health() {
        boolean healthy = pasteService.isDatabaseHealthy();
        return ResponseEntity.ok(new HealthResponse(healthy));
    }
    
    @PostMapping("/api/pastes")
    public ResponseEntity<?> createPaste(
            @RequestBody CreatePasteRequest request,
            HttpServletRequest httpRequest) {
        
        // Validate content
        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            return ResponseEntity
                    .badRequest()
                    .body(new ErrorResponse("Content is required and cannot be empty"));
        }
        
        // Validate ttl_seconds
        if (request.getTtl_seconds() != null && request.getTtl_seconds() < 1) {
            return ResponseEntity
                    .badRequest()
                    .body(new ErrorResponse("ttl_seconds must be at least 1"));
        }
        
        // Validate max_views
        if (request.getMax_views() != null && request.getMax_views() < 1) {
            return ResponseEntity
                    .badRequest()
                    .body(new ErrorResponse("max_views must be at least 1"));
        }
        
        long currentTime = pasteService.getCurrentTime(httpRequest);
        
        Paste paste = pasteService.createPaste(
                request.getContent(),
                request.getTtl_seconds(),
                request.getMax_views(),
                currentTime
        );
        
        String url = "/p/" + paste.getId();
        
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new CreatePasteResponse(paste.getId(), url));
    }
    
    @GetMapping("/api/pastes/{id}")
    public ResponseEntity<?> getPaste(
            @PathVariable String id,
            HttpServletRequest httpRequest) {
        
        long currentTime = pasteService.getCurrentTime(httpRequest);
        
        Optional<Paste> pasteOpt = pasteService.getPasteAndIncrementView(id, currentTime);
        
        if (pasteOpt.isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("Paste not found or expired"));
        }
        
        Paste paste = pasteOpt.get();
        
        return ResponseEntity.ok(new PasteResponse(
                paste.getContent(),
                paste.getRemainingViews(),
                paste.getExpiresAt()
        ));
    }
    
    @GetMapping("/p/{id}")
    public ResponseEntity<String> viewPasteHtml(
            @PathVariable String id,
            HttpServletRequest httpRequest) {
        
        long currentTime = pasteService.getCurrentTime(httpRequest);
        
        Optional<Paste> pasteOpt = pasteService.getPasteAndIncrementView(id, currentTime);
        
        if (pasteOpt.isEmpty()) {
            String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <title>Paste Not Found</title>
                        <style>
                            body { font-family: Arial, sans-serif; margin: 40px; }
                            .error { color: #d32f2f; }
                        </style>
                    </head>
                    <body>
                        <h1 class="error">404 - Paste Not Found</h1>
                        <p>This paste does not exist or has expired.</p>
                    </body>
                    </html>
                    """;
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .header("Content-Type", "text/html; charset=UTF-8")
                    .body(html);
        }
        
        Paste paste = pasteOpt.get();
        
        // Escape HTML to prevent XSS
        String escapedContent = escapeHtml(paste.getContent());
        
        String html = String.format("""
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <title>Paste</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 40px; background-color: #f5f5f5; }
                        .container { background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }
                        .content { white-space: pre-wrap; word-wrap: break-word; background: #f9f9f9; padding: 15px; border-radius: 4px; border: 1px solid #ddd; }
                        .info { margin-top: 20px; color: #666; font-size: 14px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <h1>Paste</h1>
                        <div class="content">%s</div>
                        <div class="info">
                            %s
                        </div>
                    </div>
                </body>
                </html>
                """,
                escapedContent,
                getInfoText(paste)
        );
        
        return ResponseEntity
                .ok()
                .header("Content-Type", "text/html; charset=UTF-8")
                .body(html);
    }
    
    private String escapeHtml(String text) {
        if (text == null) return "";
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }
    
    private String getInfoText(Paste paste) {
        StringBuilder info = new StringBuilder();
        
        if (paste.getRemainingViews() != null) {
            info.append("Remaining views: ").append(paste.getRemainingViews());
        }
        
        if (paste.getExpiresAt() != null) {
            if (info.length() > 0) info.append(" | ");
            long secondsRemaining = (paste.getExpiresAt() - System.currentTimeMillis()) / 1000;
            info.append("Expires in: ").append(Math.max(0, secondsRemaining)).append(" seconds");
        }
        
        return info.length() > 0 ? info.toString() : "No expiration";
    }
}
