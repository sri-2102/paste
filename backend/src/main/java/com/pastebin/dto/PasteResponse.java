package com.pastebin.dto;

public class PasteResponse {
    private String content;
    private Integer remaining_views;
    private Long expires_at;

    public PasteResponse() {
    }

    public PasteResponse(String content, Integer remaining_views, Long expires_at) {
        this.content = content;
        this.remaining_views = remaining_views;
        this.expires_at = expires_at;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getRemaining_views() {
        return remaining_views;
    }

    public void setRemaining_views(Integer remaining_views) {
        this.remaining_views = remaining_views;
    }

    public Long getExpires_at() {
        return expires_at;
    }

    public void setExpires_at(Long expires_at) {
        this.expires_at = expires_at;
    }
}
