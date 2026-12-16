package com.dealabs.landchat.utils;

import com.dealabs.landchat.models.Reaction;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReactionUtils {

    public static final String[] QUICK_REACTIONS = {"❤️", "😂", "😮", "😢", "😡", "👍", "🔥"};
    private static final Gson gson = new Gson();

    public static List<Reaction> parseReactions(String reactionsJson) {
        if (reactionsJson == null || reactionsJson.isEmpty()) return new ArrayList<>();
        Type type = new TypeToken<List<Reaction>>() {}.getType();
        List<Reaction> list = gson.fromJson(reactionsJson, type);
        return list != null ? list : new ArrayList<>();
    }

    public static String toggleReaction(String reactionsJson, String emoji, String userId, String userName) {
        List<Reaction> reactions = parseReactions(reactionsJson);
        Reaction existingSame = null;
        Reaction existingAny = null;
        for (Reaction r : reactions) {
            if (r.userId.equals(userId)) {
                existingAny = r;
                if (r.emoji.equals(emoji)) {
                    existingSame = r;
                }
                break;
            }
        }

        if (existingSame != null) {
            reactions.remove(existingSame);
        } else {
            if (existingAny != null) {
                reactions.remove(existingAny);
            }
            reactions.add(new Reaction(emoji, userId, userName));
        }
        return gson.toJson(reactions);
    }

    public static Map<String, List<Reaction>> groupByEmoji(String reactionsJson) {
        Map<String, List<Reaction>> map = new LinkedHashMap<>();
        for (Reaction r : parseReactions(reactionsJson)) {
            map.computeIfAbsent(r.emoji, k -> new ArrayList<>()).add(r);
        }
        return map;
    }
}
