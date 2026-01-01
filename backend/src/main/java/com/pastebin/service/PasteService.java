package com.pastebin.service;

import com.pastebin.entity.Paste;
import com.pastebin.repository.PasteRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class PasteService {
    
    private final PasteRepository pasteRepository;
    
    @Value("${test.mode}")
    private String testMode;
    
    public PasteService(PasteRepository pasteRepository) {
        this.pasteRepository = pasteRepository;
    }
    
    public long getCurrentTime(HttpServletRequest request) {
        if ("1".equals(testMode)) {
            String testNowHeader = request.getHeader("x-test-now-ms");
            if (testNowHeader != null) {
                try {
                    return Long.parseLong(testNowHeader);
                } catch (NumberFormatException e) {
                    // Fall back to system time
                }
            }
        }
        return System.currentTimeMillis();
    }
    
    @Transactional
    public Paste createPaste(String content, Integer ttlSeconds, Integer maxViews, long currentTimeMs) {
        Paste paste = new Paste(content, ttlSeconds, maxViews, currentTimeMs);
        return pasteRepository.save(paste);
    }
    
    @Transactional
    public Optional<Paste> getPasteAndIncrementView(String id, long currentTimeMs) {
        Optional<Paste> pasteOpt = pasteRepository.findByIdWithLock(id);
        
        if (pasteOpt.isEmpty()) {
            return Optional.empty();
        }
        
        Paste paste = pasteOpt.get();
        
        // Check if expired before incrementing view
        if (paste.isExpired(currentTimeMs)) {
            return Optional.empty();
        }
        
        // Check if incrementing would exceed max views
        if (paste.getMaxViews() != null && paste.getViewCount() >= paste.getMaxViews()) {
            return Optional.empty();
        }
        
        // Increment view count
        paste.setViewCount(paste.getViewCount() + 1);
        pasteRepository.save(paste);
        
        return Optional.of(paste);
    }
    
    public boolean isDatabaseHealthy() {
        try {
            pasteRepository.count();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
