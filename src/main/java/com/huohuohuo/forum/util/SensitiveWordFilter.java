package com.huohuohuo.forum.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 敏感词过滤：启动时从 classpath:sensitive-words.txt 加载词库，构建 Trie（字典树）。
 *
 * <p>命中敏感词时把原始文本中的对应字符替换成 {@value #MASK_CHAR}，内容照常入库/发送。
 * 匹配前会忽略空白、标点、符号、零宽字符，并对英文做小写转换，
 * 因此「敏 感 词」「敏*感*词」「FUCK」这类变形也能识别；替换时按原始下标打码，
 * 不会破坏富文本中未命中的内容。</p>
 *
 * <p>词库文件一行一个词，# 开头为注释。修改词库后重启后端生效。</p>
 */
@Slf4j
@Component
public class SensitiveWordFilter {

    private static final char MASK_CHAR = '*';
    private static final String DICT_FILE = "sensitive-words.txt";

    private final TrieNode root = new TrieNode();
    private volatile int wordCount = 0;

    @PostConstruct
    public void load() {
        try (InputStream in = SensitiveWordFilter.class.getClassLoader().getResourceAsStream(DICT_FILE)) {
            if (in == null) {
                log.warn("[sensitive] 未找到词库 {}，敏感词过滤将不生效", DICT_FILE);
                return;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            int count = 0;
            while ((line = reader.readLine()) != null) {
                String word = line.trim();
                if (word.isEmpty() || word.startsWith("#")) {
                    continue;
                }
                if (addWord(word)) {
                    count++;
                }
            }
            wordCount = count;
            log.info("[sensitive] 敏感词库加载完成，共 {} 个词", count);
        } catch (IOException e) {
            log.error("[sensitive] 敏感词库加载失败，过滤将不生效", e);
        }
    }

    /**
     * 将文本中的敏感词替换为 *。
     *
     * @param text 原始文本，允许为 null
     * @return 打码后的文本；未命中时原样返回
     */
    public String mask(String text) {
        if (text == null || text.isEmpty() || wordCount == 0) {
            return text;
        }

        // 1. 生成用于匹配的归一化文本，并记录每个字符在原文中的下标
        int length = text.length();
        StringBuilder cleaned = new StringBuilder(length);
        int[] originIndex = new int[length];
        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            if (isIgnored(c)) {
                continue;
            }
            originIndex[cleaned.length()] = i;
            cleaned.append(Character.toLowerCase(c));
        }
        int n = cleaned.length();
        if (n == 0) {
            return text;
        }

        // 2. 逐位置尝试最长匹配，标记命中区间
        boolean[] hit = new boolean[length];
        boolean found = false;
        int i = 0;
        while (i < n) {
            TrieNode node = root;
            int j = i;
            int lastMatch = -1;
            while (j < n) {
                node = node.next.get(cleaned.charAt(j));
                if (node == null) {
                    break;
                }
                if (node.terminal) {
                    lastMatch = j;
                }
                j++;
            }
            if (lastMatch >= 0) {
                int start = originIndex[i];
                int end = originIndex[lastMatch];
                for (int k = start; k <= end; k++) {
                    hit[k] = true;
                }
                found = true;
                i = lastMatch + 1;
            } else {
                i++;
            }
        }
        if (!found) {
            return text;
        }

        // 3. 按下标回填打码字符
        char[] chars = text.toCharArray();
        for (int k = 0; k < chars.length; k++) {
            if (hit[k]) {
                chars[k] = MASK_CHAR;
            }
        }
        return new String(chars);
    }

    private boolean addWord(String word) {
        StringBuilder normalized = new StringBuilder(word.length());
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (!isIgnored(c)) {
                normalized.append(Character.toLowerCase(c));
            }
        }
        if (normalized.length() == 0) {
            return false;
        }
        TrieNode node = root;
        for (int i = 0; i < normalized.length(); i++) {
            node = node.next.computeIfAbsent(normalized.charAt(i), k -> new TrieNode());
        }
        node.terminal = true;
        return true;
    }

    /** 匹配时忽略的字符：空白、控制字符、标点与符号（用于识破「敏 感 词」这类插字符的变形） */
    private static boolean isIgnored(char c) {
        if (c <= ' ' || c == '\u00A0' || c == '\u3000' || c == '\u200B' || c == '\uFEFF') {
            return true;
        }
        switch (Character.getType(c)) {
            case Character.CONTROL:
            case Character.FORMAT:
            case Character.SPACE_SEPARATOR:
            case Character.LINE_SEPARATOR:
            case Character.PARAGRAPH_SEPARATOR:
            case Character.CONNECTOR_PUNCTUATION:
            case Character.DASH_PUNCTUATION:
            case Character.START_PUNCTUATION:
            case Character.END_PUNCTUATION:
            case Character.INITIAL_QUOTE_PUNCTUATION:
            case Character.FINAL_QUOTE_PUNCTUATION:
            case Character.OTHER_PUNCTUATION:
            case Character.MATH_SYMBOL:
            case Character.CURRENCY_SYMBOL:
            case Character.MODIFIER_SYMBOL:
            case Character.OTHER_SYMBOL:
                return true;
            default:
                return false;
        }
    }

    private static final class TrieNode {
        private final Map<Character, TrieNode> next = new HashMap<>();
        private boolean terminal;
    }
}
