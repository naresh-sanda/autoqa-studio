package com.autoqa.studio.execution.ui;

import com.microsoft.playwright.Page;
import org.springframework.stereotype.Component;

@Component
public class AccessibilitySnapshotExtractor {

    private static final int MAX_DOM_CHARS = 12_000;

    public record PageContextSnapshot(String ariaSnapshot, String sanitizedDom) {}

    public PageContextSnapshot capture(Page page) {
        String aria = "";
        try {
            aria = page.locator("body").ariaSnapshot();
        } catch (Exception ignored) {
            aria = "";
        }

        String dom = "";
        try {
            Object raw = page.evaluate("""
                    () => {
                      const clone = document.body.cloneNode(true);
                      clone.querySelectorAll('script,style,noscript,svg,iframe,link').forEach(el => el.remove());
                      clone.querySelectorAll('input[type="password"], [data-sensitive]').forEach(el => {
                        el.setAttribute('value', '[MASKED]');
                      });
                      return clone.innerHTML.replace(/\\s+/g, ' ').trim();
                    }
                    """);
            if (raw != null) {
                dom = raw.toString();
                if (dom.length() > MAX_DOM_CHARS) {
                    dom = dom.substring(0, MAX_DOM_CHARS);
                }
            }
        } catch (Exception ignored) {
            dom = "";
        }
        return new PageContextSnapshot(aria, dom);
    }
}
