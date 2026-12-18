package com.huohuohuo.forum.util;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 富文本入库前的危险内容拦截（纵深防御）。
 *
 * 主防线在前端：utils/sanitize.js 用 DOMParser 白名单净化后才交给 v-html 渲染。
 * 这里防止攻击者绕过前端、直接调用发帖/评论接口把可执行标签写进数据库。
 * 只做「明显的危险特征检测并拒绝」，不改写用户内容，也不引入第三方依赖，
 * 保证 Maven 构建在离线环境下同样可用。
 */
public final class HtmlSanitizer {

    private static final Pattern CONTROL_AND_SPACE = Pattern.compile("[\\u0000-\\u0020\\u007F]+");

    private static final Pattern[] DANGEROUS = {
            // 可执行 / 可加载外部资源的标签
            Pattern.compile("<(?:script|iframe|object|embed|svg|math|link|meta|base|form|input|button|textarea|select|option|style|template|noscript|audio|video|source|track|marquee|frameset|frame|applet|portal)\\b"),
            // 危险协议（HTML 实体解码后的值也会落到这一类）
            Pattern.compile("(?:javascript|vbscript)\\s*:"),
            Pattern.compile("data\\s*:\\s*text/html"),
            // 明确的事件处理器属性，避免误伤普通英文文本
            Pattern.compile("on(?:abort|blur|change|click|contextmenu|dblclick|drag|dragend|dragenter|dragleave|dragover|dragstart|drop|error|focus|focusin|focusout|input|keydown|keypress|keyup|load|mousedown|mouseenter|mouseleave|mousemove|mouseout|mouseover|mouseup|paste|reset|resize|scroll|select|submit|toggle|unload|wheel|animationstart|animationend|animationiteration|transitionend|pointerdown|pointerup|pointermove|touchstart|touchend|touchmove)\\s*="),
            Pattern.compile("srcdoc\\s*="),
            Pattern.compile("url\\s*\\(\\s*['\"]?\\s*(?:javascript|vbscript)\\s*:"),
    };

    private HtmlSanitizer() {
    }

    /**
     * @param value     待检查的富文本（为 null / 空串时直接通过）
     * @param fieldName 用于错误提示的字段名
     * @throws RuntimeException 命中危险特征时拒绝入库
     */
    public static void assertSafe(String value, String fieldName) {
        if (value == null || value.isEmpty()) {
            return;
        }
        // 去掉空白与控制字符，防止 "java script:"、"< scr ipt>" 之类的绕过
        String normalized = CONTROL_AND_SPACE.matcher(value.toLowerCase(Locale.ROOT)).replaceAll("");
        for (Pattern pattern : DANGEROUS) {
            if (pattern.matcher(normalized).find()) {
                throw new RuntimeException(fieldName + "包含不被允许的 HTML/脚本内容");
            }
        }
    }
}
