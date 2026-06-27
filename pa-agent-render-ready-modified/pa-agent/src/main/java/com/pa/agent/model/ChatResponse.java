package com.pa.agent.model;

import java.time.LocalDateTime;

public class ChatResponse {
    private String reply;
    private boolean success;
    private String error;
    private String timestamp;

    public static ChatResponse ok(String reply) {
        ChatResponse r = new ChatResponse();
        r.reply = reply;
        r.success = true;
        r.timestamp = LocalDateTime.now().toString();
        return r;
    }

    public static ChatResponse error(String msg) {
        ChatResponse r = new ChatResponse();
        r.success = false;
        r.error = msg;
        return r;
    }

    public String getReply() { return reply; }
    public boolean isSuccess() { return success; }
    public String getError() { return error; }
    public String getTimestamp() { return timestamp; }
}
