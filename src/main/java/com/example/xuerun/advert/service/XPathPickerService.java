package com.example.xuerun.advert.service;

import com.example.xuerun.advert.config.AppProperties;
import com.example.xuerun.advert.util.AutomaticOpenChrome;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 可视化 XPath 取点会话管理。
 *
 * <p>每个会话持有一个独立的 headless 浏览器实例，操作员在截图上点击后，
 * 服务端通过 document.elementFromPoint 命中元素并生成唯一 XPath。</p>
 */
@Service
public class XPathPickerService {

    private static final Logger logger = LoggerFactory.getLogger(XPathPickerService.class);

    private static final int MAX_SESSIONS = 4;
    private static final long IDLE_TIMEOUT_MILLIS = TimeUnit.MINUTES.toMillis(10);
    private static final int MAX_URL_LENGTH = 2048;

    private static final String METRICS_SCRIPT =
            "return {vw: window.innerWidth, vh: window.innerHeight,"
                    + " sx: window.scrollX, sy: window.scrollY,"
                    + " docW: document.documentElement.scrollWidth,"
                    + " docH: document.documentElement.scrollHeight,"
                    + " dpr: window.devicePixelRatio || 1};";

    private static final String SCROLL_SCRIPT =
            "var absolute = arguments[0]; var delta = arguments[1] || 0;"
                    + "var top = (absolute === null || absolute === undefined)"
                    + " ? window.scrollY + delta : absolute;"
                    + "window.scrollTo(0, Math.max(0, top));"
                    + "return {sx: window.scrollX, sy: window.scrollY,"
                    + " docH: document.documentElement.scrollHeight,"
                    + " vh: window.innerHeight};";

    private final Map<String, PickerSession> sessions = new ConcurrentHashMap<>();
    private final ReentrantLock openLock = new ReentrantLock();
    private ScheduledExecutorService cleaner;

    @Autowired
    private AutomaticOpenChrome automaticOpenChrome;

    @Autowired
    private AppProperties appProperties;

    private String pickerScript;
    private String resolverScript;

    @PostConstruct
    public void init() {
        pickerScript = readClasspath("xpath/picker.js");
        resolverScript = readClasspath("xpath/resolver.js");
        cleaner = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "xpath-picker-cleaner");
            thread.setDaemon(true);
            return thread;
        });
        cleaner.scheduleWithFixedDelay(this::cleanupIdleSessions, 2, 2, TimeUnit.MINUTES);
    }

    @PreDestroy
    public void destroy() {
        if (cleaner != null) {
            cleaner.shutdownNow();
        }
        for (PickerSession session : new ArrayList<>(sessions.values())) {
            closeSession(session, true);
        }
    }

    public Map<String, Object> open(String rawUrl) {
        String url = normalizeUrl(rawUrl);
        openLock.lock();
        try {
            if (sessions.size() >= MAX_SESSIONS) {
                throw new IllegalStateException("同时打开的取点会话已达上限（" + MAX_SESSIONS
                        + " 个），请先关闭不再使用的会话或稍后重试");
            }

            Path profileDir;
            try {
                Path base = appProperties.resolvedChromeUserDataDir();
                Files.createDirectories(base);
                profileDir = Files.createTempDirectory(base, "picker-");
            } catch (IOException e) {
                throw new IllegalStateException("创建浏览器临时配置目录失败: " + e.getMessage(), e);
            }

            PickerSession session = new PickerSession(UUID.randomUUID().toString().replace("-", ""), profileDir);
            try {
                session.driver = automaticOpenChrome.createDriver(profileDir);
                sessions.put(session.id, session);
                navigate(session, () -> session.driver.get(url));
                session.touch();
                return snapshot(session);
            } catch (RuntimeException e) {
                closeSession(session, true);
                throw e;
            }
        } finally {
            openLock.unlock();
        }
    }

    public Map<String, Object> refresh(String sessionId) {
        PickerSession session = requireSession(sessionId);
        session.lock.lock();
        try {
            navigate(session, () -> session.driver.navigate().refresh());
            session.touch();
            return snapshot(session);
        } finally {
            session.lock.unlock();
        }
    }

    public Map<String, Object> back(String sessionId) {
        PickerSession session = requireSession(sessionId);
        session.lock.lock();
        try {
            navigate(session, () -> session.driver.navigate().back());
            session.touch();
            return snapshot(session);
        } finally {
            session.lock.unlock();
        }
    }

    public Map<String, Object> scroll(String sessionId, Integer absoluteY, Integer deltaY) {
        PickerSession session = requireSession(sessionId);
        session.lock.lock();
        try {
            JavascriptExecutor js = (JavascriptExecutor) session.driver;
            js.executeScript(SCROLL_SCRIPT, absoluteY, deltaY == null ? 0 : deltaY);
            sleep(250);
            session.touch();
            return snapshot(session);
        } finally {
            session.lock.unlock();
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> pick(String sessionId, double x, double y) {
        PickerSession session = requireSession(sessionId);
        session.lock.lock();
        try {
            Map<String, Object> metrics = metrics(session.driver);
            double viewportWidth = toDouble(metrics.get("vw"));
            double viewportHeight = toDouble(metrics.get("vh"));
            if (x < 0 || y < 0 || x > viewportWidth || y > viewportHeight) {
                throw new IllegalArgumentException("点击坐标超出当前视口范围");
            }

            JavascriptExecutor js = (JavascriptExecutor) session.driver;
            Object raw = js.executeScript(pickerScript, x, y);
            if (!(raw instanceof Map)) {
                throw new IllegalStateException("页面未返回取点结果，请刷新后重试");
            }
            Map<String, Object> result = new LinkedHashMap<>((Map<String, Object>) raw);
            Boolean found = (Boolean) result.get("found");
            String xpath = result.get("xpath") == null ? null : String.valueOf(result.get("xpath"));
            if (Boolean.TRUE.equals(found) && StringUtils.hasText(xpath)) {
                int count = session.driver.findElements(By.xpath(xpath)).size();
                result.put("count", count);
                if (count != 1) {
                    result.put("warning", "生成的 XPath 命中 " + count + " 个元素，建议手工微调或换一个位置点击");
                } else {
                    String tag = result.get("tag") == null ? "" : String.valueOf(result.get("tag"));
                    if ("html".equals(tag) || "body".equals(tag)) {
                        result.put("warning", "点击位置是整页容器 <" + tag
                                + ">，保存后会对整页截图，建议点击页面中的具体元素");
                    }
                }
            }
            session.touch();
            return result;
        } finally {
            session.lock.unlock();
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> resolve(String sessionId, String xpath) {
        if (!StringUtils.hasText(xpath)) {
            throw new IllegalArgumentException("XPath 不能为空");
        }
        PickerSession session = requireSession(sessionId);
        session.lock.lock();
        try {
            JavascriptExecutor js = (JavascriptExecutor) session.driver;
            Object raw = js.executeScript(resolverScript, xpath);
            if (!(raw instanceof Map)) {
                throw new IllegalStateException("页面未返回校验结果，请刷新后重试");
            }
            Map<String, Object> result = new LinkedHashMap<>((Map<String, Object>) raw);
            Boolean valid = (Boolean) result.get("valid");
            if (Boolean.TRUE.equals(valid)) {
                try {
                    int count = session.driver.findElements(By.xpath(xpath)).size();
                    result.put("count", count);
                } catch (WebDriverException e) {
                    result.put("valid", false);
                    result.put("count", -1);
                    result.put("message", "XPath 无法被 By.xpath 解析: " + shortMessage(e));
                }
            }
            session.touch();
            return result;
        } finally {
            session.lock.unlock();
        }
    }

    public void close(String sessionId) {
        PickerSession session = sessions.get(sessionId);
        if (session != null) {
            closeSession(session, false);
        }
    }

    private void closeSession(PickerSession session, boolean removeOnly) {
        sessions.remove(session.id);
        session.lock.lock();
        try {
            if (session.driver != null) {
                try {
                    session.driver.quit();
                } catch (Exception e) {
                    logger.warn("关闭取点浏览器失败: {}", e.getMessage());
                }
                session.driver = null;
            }
        } finally {
            session.lock.unlock();
        }
        deleteProfile(session.profileDir);
    }

    private void cleanupIdleSessions() {
        long now = System.currentTimeMillis();
        for (Iterator<PickerSession> iterator = sessions.values().iterator(); iterator.hasNext(); ) {
            PickerSession session = iterator.next();
            if (now - session.lastAccess > IDLE_TIMEOUT_MILLIS) {
                logger.info("清理超时取点会话: {}", session.id);
                closeSession(session, true);
            }
        }
    }

    private PickerSession requireSession(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            throw new IllegalArgumentException("会话标识不能为空");
        }
        PickerSession session = sessions.get(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("取点会话不存在或已过期，请重新打开网址");
        }
        return session;
    }

    private Map<String, Object> snapshot(PickerSession session) {
        WebDriver driver = session.driver;
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("sessionId", session.id);
        view.put("url", safeCurrentUrl(driver));
        view.put("title", safeTitle(driver));

        Map<String, Object> metrics = metrics(driver);
        view.put("viewportWidth", metrics.get("vw"));
        view.put("viewportHeight", metrics.get("vh"));
        view.put("scrollX", metrics.get("sx"));
        view.put("scrollY", metrics.get("sy"));
        view.put("documentWidth", metrics.get("docW"));
        view.put("documentHeight", metrics.get("docH"));
        view.put("devicePixelRatio", metrics.get("dpr"));

        byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        view.put("screenshot", "data:image/png;base64,"
                + Base64.getEncoder().encodeToString(png));
        return view;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> metrics(WebDriver driver) {
        Object value = ((JavascriptExecutor) driver).executeScript(METRICS_SCRIPT);
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        throw new IllegalStateException("无法获取页面视口信息");
    }

    private void navigate(PickerSession session, Runnable action) {
        try {
            action.run();
        } catch (WebDriverException e) {
            // 页面超时但 DOM 可能已可用，继续尝试截图；彻底失败时抛出
            logger.warn("页面导航告警: {}", shortMessage(e));
            if (session.driver == null) {
                throw e;
            }
        }
        dismissAlert(session.driver);
        try {
            new WebDriverWait(session.driver, Duration.ofSeconds(8)).until(d ->
                    "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        } catch (Exception ignored) {
            // 有些页面长期处于 loading，仍允许操作员查看当前截图
        }
        sleep(400);
    }

    private void dismissAlert(WebDriver driver) {
        try {
            driver.switchTo().alert().dismiss();
        } catch (NoAlertPresentException ignored) {
            // 没有弹窗
        } catch (Exception ignored) {
            // 某些页面切换弹窗上下文会短暂失败，忽略
        }
    }

    private String normalizeUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            throw new IllegalArgumentException("请输入要打开的网址");
        }
        String url = rawUrl.trim();
        if (url.length() > MAX_URL_LENGTH) {
            throw new IllegalArgumentException("网址过长");
        }
        if (!url.matches("(?i)^https?://.*")) {
            url = "https://" + url;
        }
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (scheme == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException("只支持 http 或 https 网址");
            }
            if (uri.getHost() == null || uri.getHost().isEmpty()) {
                throw new IllegalArgumentException("网址格式不正确，缺少主机名");
            }
            return uri.toString();
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("网址格式不正确: " + e.getMessage());
        }
    }

    private String readClasspath(String path) {
        try (InputStream input = new ClassPathResource(path).getInputStream()) {
            return StreamUtils.copyToString(input, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("加载取点脚本失败: " + path, e);
        }
    }

    private String safeCurrentUrl(WebDriver driver) {
        try {
            return driver.getCurrentUrl();
        } catch (Exception e) {
            return "";
        }
    }

    private String safeTitle(WebDriver driver) {
        try {
            return driver.getTitle();
        } catch (Exception e) {
            return "";
        }
    }

    private double toDouble(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0D;
    }

    private String shortMessage(Throwable e) {
        String message = e.getMessage();
        if (message == null) {
            return e.getClass().getSimpleName();
        }
        int line = message.indexOf('\n');
        return line > 0 ? message.substring(0, line) : message;
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void deleteProfile(Path profileDir) {
        if (profileDir == null) {
            return;
        }
        try {
            Path base = appProperties.resolvedChromeUserDataDir()
                    .toAbsolutePath().normalize();
            Path target = profileDir.toAbsolutePath().normalize();
            if (!target.startsWith(base)
                    || target.getFileName() == null
                    || !target.getFileName().toString().startsWith("picker-")) {
                return;
            }
            Files.walk(target)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                            // Chrome 退出后可能短暂占用文件，忽略即可
                        }
                    });
        } catch (IOException e) {
            logger.debug("清理浏览器临时目录失败: {}", e.getMessage());
        }
    }

    private static final class PickerSession {
        private final String id;
        private final Path profileDir;
        private final ReentrantLock lock = new ReentrantLock();
        private volatile long lastAccess = System.currentTimeMillis();
        private WebDriver driver;

        private PickerSession(String id, Path profileDir) {
            this.id = id;
            this.profileDir = profileDir;
        }

        private void touch() {
            this.lastAccess = System.currentTimeMillis();
        }
    }
}
