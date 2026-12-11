package com.example.releves.telegram.handler;


import java.util.ArrayList;
import java.util.List;

public final class MessageSplitter {

    public static final int TELEGRAM_LIMIT = 4096;

    private static final String[] SEPARATORS = {"\n\n", "\n", " "};

    private MessageSplitter() {
    }

    public static List<String> split(String text) {

        return split(text, TELEGRAM_LIMIT);
    }

    static List<String> split(String text, int maxLength) {

        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<String> parts = new ArrayList<>();

        String rest = text.strip();

        while (rest.length() > maxLength) {

            int cut = cutIndex(rest, maxLength);

            parts.add(rest.substring(0, cut).stripTrailing());

            rest = rest.substring(cut).stripLeading();
        }

        if (!rest.isEmpty()) {
            parts.add(rest);
        }

        return List.copyOf(parts);
    }


    private static int cutIndex(String text, int maxLength) {

        int minimum = maxLength / 2;

        for (String separator : SEPARATORS) {

            int index = text.lastIndexOf(separator, maxLength);

            if (index >= minimum) {
                return index;
            }
        }

        int cut = maxLength;

        if (Character.isHighSurrogate(text.charAt(cut - 1))) {
            cut--;
        }

        return cut;
    }
}
