package com.murdemessages.mobile;

import org.json.JSONObject;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Message {
    public final long id;
    public final String nickname;
    public final String body;
    public final String photoUri;
    public final long createdAt;
    public final String reactionsJson;

    public Message(long id, String nickname, String body, String photoUri, long createdAt, String reactionsJson) {
        this.id = id;
        this.nickname = nickname;
        this.body = body;
        this.photoUri = photoUri;
        this.createdAt = createdAt;
        this.reactionsJson = reactionsJson == null ? "{}" : reactionsJson;
    }

    public Map<String, Integer> reactions() {
        Map<String, Integer> result = new LinkedHashMap<>();
        try {
            JSONObject json = new JSONObject(reactionsJson);
            Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                result.put(key, json.optInt(key, 0));
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public int reactionTotal() {
        int total = 0;
        for (Integer value : reactions().values()) total += value;
        return total;
    }
}
