package com.autoqa.studio.execution.ui;

import com.autoqa.studio.authoring.TestStepEntity;
import com.autoqa.studio.common.SsrfGuard;
import com.autoqa.studio.execution.orchestrator.VariableResolver;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PlaywrightRunner {

    private static final Pattern ROLE_PATTERN = Pattern.compile("^([a-zA-Z0-9_-]+)\\[name=['\"](.+)['\"]]$");

    public interface SelfHealHook {
        Optional<HealedLocatorProposal> tryHeal(Page page, TestStepEntity step, String effectiveLocator);
    }

    public record HealedLocatorProposal(String strategy, String locator, double confidenceScore, String reasoning) {}

    public record UiStepOutcome(
            String status,
            String effectiveLocator,
            String screenshotPath,
            String errorMessage,
            HealedLocatorProposal healedProposal
    ) {}

    private final SsrfGuard ssrfGuard;
    private final VariableResolver variableResolver;

    public PlaywrightRunner(SsrfGuard ssrfGuard, VariableResolver variableResolver) {
        this.ssrfGuard = ssrfGuard;
        this.variableResolver = variableResolver;
    }

    public Browser launchBrowser(Playwright playwright, String browserName, boolean headless) {
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions().setHeadless(headless);
        return switch (browserName == null ? "CHROMIUM" : browserName.toUpperCase()) {
            case "FIREFOX" -> playwright.firefox().launch(options);
            case "WEBKIT" -> playwright.webkit().launch(options);
            default -> playwright.chromium().launch(options);
        };
    }

    public void startTracing(BrowserContext context) {
        context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
    }

    public String stopTracing(BrowserContext context, String runId, String caseId) {
        try {
            Path dir = Path.of("storage", "artifacts", runId);
            Files.createDirectories(dir);
            Path traceFile = dir.resolve(caseId + "-trace.zip");
            context.tracing().stop(new Tracing.StopOptions().setPath(traceFile));
            return traceFile.toString();
        } catch (Exception ex) {
            return null;
        }
    }

    public void waitForSpinnersHidden(Page page, List<String> spinnerSelectors, int timeoutMs) {
        for (String selector : spinnerSelectors) {
            try {
                page.locator(selector).first().waitFor(
                        new Locator.WaitForOptions()
                                .setState(WaitForSelectorState.HIDDEN)
                                .setTimeout(Math.min(timeoutMs, 10000))
                );
            } catch (Exception ignored) {
                // spinner not present on page
            }
        }
    }

    public UiStepOutcome executeStep(
            Page page,
            TestStepEntity step,
            VariableResolver.ResolutionContext ctx,
            int timeoutMs,
            String runId,
            boolean autoHealEnabled,
            SelfHealHook selfHealHook
    ) {
        String effectiveLocator = step.getLocatorValue();
        try {
            performAction(page, step, step.getLocatorStrategy(), effectiveLocator, ctx, timeoutMs, runId);
            return new UiStepOutcome("PASSED", effectiveLocator, null, null, null);
        } catch (TimeoutError timeoutEx) {
            if (autoHealEnabled && selfHealHook != null && effectiveLocator != null) {
                Optional<HealedLocatorProposal> healed = selfHealHook.tryHeal(page, step, effectiveLocator);
                if (healed.isPresent()) {
                    HealedLocatorProposal proposal = healed.get();
                    try {
                        performAction(page, step, proposal.strategy(), proposal.locator(), ctx, timeoutMs, runId);
                        return new UiStepOutcome("HEALED", proposal.locator(), null, null, proposal);
                    } catch (Exception retryEx) {
                        String shot = captureScreenshot(page, runId, step.getId());
                        return new UiStepOutcome("FAILED", proposal.locator(), shot, retryEx.getMessage(), proposal);
                    }
                }
            }
            String shot = captureScreenshot(page, runId, step.getId());
            return new UiStepOutcome("FAILED", effectiveLocator, shot, timeoutEx.getMessage(), null);
        } catch (Exception ex) {
            String shot = captureScreenshot(page, runId, step.getId());
            return new UiStepOutcome("FAILED", effectiveLocator, shot, ex.getMessage(), null);
        }
    }

    private void performAction(
            Page page,
            TestStepEntity step,
            String strategy,
            String locatorValue,
            VariableResolver.ResolutionContext ctx,
            int timeoutMs,
            String runId
    ) {
        String action = step.getActionType().toUpperCase();
        String input = variableResolver.resolveStepInput(step.getInputKey(), step.getInputValue(), ctx);

        switch (action) {
            case "NAVIGATE" -> {
                ssrfGuard.validateUrl(input);
                page.navigate(input, new Page.NavigateOptions().setTimeout(timeoutMs));
            }
            case "CLICK" -> resolveLocator(page, strategy, locatorValue).click(new Locator.ClickOptions().setTimeout(timeoutMs));
            case "DOUBLE_CLICK" -> resolveLocator(page, strategy, locatorValue).dblclick(new Locator.DblclickOptions().setTimeout(timeoutMs));
            case "FILL" -> resolveLocator(page, strategy, locatorValue).fill(input != null ? input : "", new Locator.FillOptions().setTimeout(timeoutMs));
            case "CLEAR" -> resolveLocator(page, strategy, locatorValue).clear(new Locator.ClearOptions().setTimeout(timeoutMs));
            case "SELECT_OPTION" -> resolveLocator(page, strategy, locatorValue).selectOption(input != null ? input : "", new Locator.SelectOptionOptions().setTimeout(timeoutMs));
            case "PRESS_KEY" -> {
                if (locatorValue != null && !locatorValue.isBlank()) {
                    resolveLocator(page, strategy, locatorValue).press(input, new Locator.PressOptions().setTimeout(timeoutMs));
                } else {
                    page.keyboard().press(input);
                }
            }
            case "UPLOAD_FILE" -> resolveLocator(page, strategy, locatorValue).setInputFiles(Path.of(input));
            case "WAIT_FOR_SELECTOR" -> resolveLocator(page, strategy, locatorValue)
                    .waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(timeoutMs));
            case "ASSERT_VISIBLE" -> resolveLocator(page, strategy, locatorValue)
                    .waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(timeoutMs));
            case "ASSERT_TEXT" -> {
                String actual = resolveLocator(page, strategy, locatorValue).innerText(new Locator.InnerTextOptions().setTimeout(timeoutMs));
                if (input != null && !actual.contains(input)) {
                    throw new AssertionError("Expected text containing '" + input + "' but found '" + actual + "'");
                }
            }
            case "ASSERT_URL" -> {
                String currentUrl = page.url();
                if (input != null && !currentUrl.contains(input)) {
                    throw new AssertionError("Expected URL containing '" + input + "' but was '" + currentUrl + "'");
                }
            }
            case "ASSERT_ELEMENT_COUNT" -> {
                int expected = Integer.parseInt(input.trim());
                int count = resolveLocator(page, strategy, locatorValue).count();
                if (count != expected) {
                    throw new AssertionError("Expected element count " + expected + " but was " + count);
                }
            }
            case "SCREENSHOT" -> captureScreenshot(page, runId, step.getId());
            default -> throw new IllegalArgumentException("Unsupported UI action: " + action);
        }
    }

    public Locator resolveLocator(Page page, String strategy, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Locator value is required");
        }
        String s = strategy == null ? "CSS" : strategy.toUpperCase();
        return switch (s) {
            case "TEST_ID" -> page.getByTestId(value);
            case "LABEL" -> page.getByLabel(value);
            case "PLACEHOLDER" -> page.getByPlaceholder(value);
            case "TEXT" -> page.getByText(value);
            case "XPATH" -> page.locator(value.startsWith("xpath=") ? value : "xpath=" + value);
            case "ROLE" -> {
                Matcher m = ROLE_PATTERN.matcher(value.trim());
                if (m.matches()) {
                    AriaRole role = AriaRole.valueOf(m.group(1).toUpperCase());
                    yield page.getByRole(role, new Page.GetByRoleOptions().setName(m.group(2)));
                }
                yield page.locator("role=" + value);
            }
            default -> page.locator(value);
        };
    }

    public String captureScreenshot(Page page, String runId, String stepId) {
        try {
            Path dir = Path.of("storage", "artifacts", runId);
            Files.createDirectories(dir);
            Path file = dir.resolve("step-" + stepId + ".png");
            page.screenshot(new Page.ScreenshotOptions().setPath(file).setFullPage(true));
            return file.toString();
        } catch (Exception ex) {
            return null;
        }
    }
}
