package com.pastebin.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "pastes")
public class Paste {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;
    
    @Column(name = "created_at", nullable = false)
    private Long createdAt;
    
    @Column(name = "expires_at")
    private Long expiresAt;
    
    @Column(name = "max_views")
    private Integer maxViews;
    
    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;
    
    public Paste() {
    }
    
    public Paste(String content, Integer ttlSeconds, Integer maxViews, long currentTimeMs) {
        this.content = content;
        this.createdAt = currentTimeMs;
        this.maxViews = maxViews;
        this.viewCount = 0;
        
        if (ttlSeconds != null && ttlSeconds > 0) {
            this.expiresAt = currentTimeMs + (ttlSeconds * 1000L);
        }
    }
    
    public boolean isExpired(long currentTimeMs) {
        return (expiresAt != null && currentTimeMs >= expiresAt) ||
               (maxViews != null && viewCount >= maxViews);
    }
    
    public Integer getRemainingViews() {
        if (maxViews == null) {
            return null;
        }
        return Math.max(0, maxViews - viewCount);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Long getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Integer getMaxViews() {
        return maxViews;
    }

    public void setMaxViews(Integer maxViews) {
        this.maxViews = maxViews;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }
}
