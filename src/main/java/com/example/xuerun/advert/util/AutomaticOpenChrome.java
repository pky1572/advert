package com.example.xuerun.advert.util;

import com.example.xuerun.advert.config.AppProperties;
import com.example.xuerun.advert.entity.Picture;
import com.example.xuerun.advert.entity.Position;
import com.example.xuerun.advert.entity.Reptile;
import com.example.xuerun.advert.entity.Website;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.interactions.Actions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 基于 Selenium 4 的页面抓取与截图实现。
 *
 * 浏览器（Chrome for Testing headless shell）与驱动（chromedriver）均随包分发，
 * 路径由外部配置指定，运行期不做任何联网下载。
 */
@Component
public class AutomaticOpenChrome {

    private static final Logger logger = LoggerFactory.getLogger(AutomaticOpenChrome.class);

    private final AppProperties appProperties;

    public AutomaticOpenChrome(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public List<Picture> OpenChrome(Website website, List<Position> positionList, List<Reptile> reptileList) {
        WebDriver driver = null;
        try {
            driver = createDriver();

            Actions action = new Actions(driver);
            JavascriptExecutor js = (JavascriptExecutor) driver;

            String url = website.getWebsiteurl();
            if (StringUtils.hasText(url)) {
                driver.get(url);
            } else {
                logger.warn("网址为空，websiteid={}", website.getWebsiteid());
            }

            List<Picture> pictureList = new ArrayList<>();
            for (Position position : positionList) {
                String screenshotUrl = null;
                try {
                    WebElement region = driver.findElement(By.xpath(position.getRegion()));
                    js.executeScript("arguments[0].scrollIntoView();", region);
                    if (StringUtils.hasText(position.getScrollarea())) {
                        action.moveToElement(driver.findElement(By.xpath(position.getScrollarea()))).perform();
                    }
                    Thread.sleep(appProperties.getChrome().getScreenshotDelayMillis());
                    screenshotUrl = captureScreenshot(driver, position);
                } catch (Exception e) {
                    logger.error("位置截图失败，locationid={}，region={}",
                            position.getLocationid(), position.getRegion(), e);
                }

                List<Picture> pList = new ArrayList<>();
                for (Reptile reptile : reptileList) {
                    if (Objects.equals(reptile.getLocationid(), position.getLocationid())) {
                        String html = driver.findElement(By.xpath(reptile.getDivtitle())).getAttribute("innerHTML");
                        List<Picture> pt = Analysis(html, website, screenshotUrl, position.getLevel());
                        if (!ObjectUtils.isEmpty(pt)) {
                            pList.addAll(pt);
                        }
                    }
                }
                pictureList.addAll(pList);
            }
            return pictureList;
        } finally {
            if (driver != null) {
                try {
                    driver.quit();
                } catch (Exception e) {
                    logger.warn("关闭浏览器失败", e);
                }
            }
        }
    }

    /**
     * 创建一个新的浏览器实例。用于自动截图，也供可视化 XPath 取点复用。
     */
    public WebDriver createDriver() {
        return createDriver(null);
    }

    /**
     * 创建浏览器实例，可指定独立的用户数据目录，避免并发会话互相抢占同一个 Chrome profile。
     */
    public WebDriver createDriver(Path userDataDir) {
        Path binaryPath = appProperties.resolvedChromeBinary();
        Path driverPath = appProperties.resolvedChromeDriver();
        assertExecutable(binaryPath, "浏览器");
        assertExecutable(driverPath, "浏览器驱动");

        Path profileDir = userDataDir != null ? userDataDir : appProperties.resolvedChromeUserDataDir();
        ChromeOptions options = buildChromeOptions(binaryPath, profileDir);

        // 显式指定驱动位置，避免 Selenium Manager 联网解析/下载驱动
        System.setProperty("webdriver.chrome.driver", driverPath.toString());
        System.setProperty("webdriver.chrome.silentOutput", "true");

        ChromeDriverService service = new ChromeDriverService.Builder()
                .usingDriverExecutable(driverPath.toFile())
                .usingAnyFreePort()
                .build();
        WebDriver driver = new ChromeDriver(service, options);
        driver.manage().timeouts().pageLoadTimeout(
                Duration.ofSeconds(appProperties.getChrome().getPageLoadTimeoutSeconds()));
        // headless shell 无窗口管理器，使用固定视口而非 maximize
        driver.manage().window().setSize(new Dimension(1920, 1080));
        return driver;
    }

    private ChromeOptions buildChromeOptions(Path binaryPath) {
        return buildChromeOptions(binaryPath, appProperties.resolvedChromeUserDataDir());
    }

    private ChromeOptions buildChromeOptions(Path binaryPath, Path userDataDir) {
        ChromeOptions options = new ChromeOptions();
        options.setBinary(binaryPath.toFile());
        options.setExperimentalOption("excludeSwitches", Collections.singletonList("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);
        options.addArguments(
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--disable-gpu",
                "--hide-scrollbars",
                "--window-size=1920,1080",
                "--disable-background-networking",
                "--disable-default-apps",
                "--disable-extensions",
                "--disable-sync",
                "--no-default-browser-check",
                "--no-first-run",
                "--user-data-dir=" + userDataDir,
                "--remote-allow-origins=*"
        );
        boolean isHeadlessShell = binaryPath.getFileName().toString().toLowerCase().contains("headless-shell");
        if (appProperties.getChrome().isHeadless() && !isHeadlessShell) {
            options.addArguments("--headless=new");
        }
        return options;
    }

    private void assertExecutable(Path path, String desc) {
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException(desc + "文件不存在: " + path
                    + "，请检查外部配置文件中的 app.chrome.binary-path / app.chrome.driver-path");
        }
        File file = path.toFile();
        if (!file.canExecute()) {
            // Linux 下随包解压后可能丢失执行权限，尝试补回
            file.setExecutable(true, false);
        }
    }

    private String captureScreenshot(WebDriver driver, Position position) throws IOException {
        Path dayDir = appProperties.resolvedScreenshotDir()
                .resolve(new SimpleDateFormat("yyyyMMdd").format(new Date()));
        Files.createDirectories(dayDir);
        String fileName = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date())
                + "_" + position.getLocationid() + ".png";
        Path target = dayDir.resolve(fileName);

        File source = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
        Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        logger.info("截图已保存: {}", target);
        return target.toString();
    }

    public List<Picture> Analysis(String html, Website website, String screenshoturl, String level) {
        List<Picture> pictureList = new ArrayList<>();
        List<String> list = AnalysisRegEx(html, "<a[^>]*?href=[\"'](?<url>[^\"']*?)[\"'][^>]*?>(?<text>[\\w\\W]*?)</a>");
        String url = website.getWebsiteurl();
        int websiteid = website.getWebsiteid();
        String websitename = website.getWebsitename();
        for (String str : list) {
            Picture picture = new Picture();
            picture.setWebsiteid(websiteid);
            picture.setWebsitename(websitename);
            picture.setWebsiteurl(url);
            List<String> urls = AnalysisRegEx(str, "http([^\"]*)");
            if (urls.isEmpty()) {
                continue;
            }
            picture.setArticleurl(urls.get(0));
            List<String> titles = AnalysisRegEx(str, ">[^<]*</");
            picture.setTitle(titles.isEmpty() ? "" : HandleString(titles.get(0)));
            picture.setPictreurl(screenshoturl);
            picture.setLevel(level);
            pictureList.add(picture);
        }
        return pictureList;
    }

    public List<String> AnalysisRegEx(String str, String reg) {
        Pattern patten = Pattern.compile(reg);
        Matcher matcher = patten.matcher(str);
        List<String> matchStrs = new ArrayList<>();
        while (matcher.find()) {
            matchStrs.add(matcher.group());
        }
        return matchStrs;
    }

    public String HandleString(String str) {
        Pattern patten = Pattern.compile("[\\u4e00-\\u9fa5_a-zA-Z0-9]+");
        Matcher matcher = patten.matcher(str);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            sb.append(matcher.group());
        }
        return sb.toString();
    }
}
