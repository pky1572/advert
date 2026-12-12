package com.example.xuerun.advert.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 应用外部配置。
 *
 * 所有与运行环境相关的路径（浏览器、驱动、截图、导出、日志）均通过
 * 外部配置文件（jar 同级 config/application.properties）指定，
 * 支持相对路径（相对于进程工作目录）与绝对路径，避免任何硬编码。
 */
@ConfigurationProperties(prefix = "app")
public class AppProperties implements InitializingBean {

    private final Chrome chrome = new Chrome();
    private final Storage storage = new Storage();

    public Chrome getChrome() {
        return chrome;
    }

    public Storage getStorage() {
        return storage;
    }

    /** 解析为绝对路径（相对路径基于进程工作目录）。 */
    public static Path resolve(String value) {
        Path path = Paths.get(value);
        if (!path.isAbsolute()) {
            path = Paths.get(System.getProperty("user.dir")).resolve(path);
        }
        return path.normalize().toAbsolutePath();
    }

    public Path resolvedChromeBinary() {
        return resolve(chrome.getBinaryPath());
    }

    public Path resolvedChromeDriver() {
        return resolve(chrome.getDriverPath());
    }

    public Path resolvedChromeUserDataDir() {
        return resolve(chrome.getUserDataDir());
    }

    public Path resolvedScreenshotDir() {
        return resolve(storage.getScreenshotDir());
    }

    public Path resolvedExportDir() {
        return resolve(storage.getExportDir());
    }

    public Path resolvedLogDir() {
        return resolve(storage.getLogDir());
    }

    @Override
    public void afterPropertiesSet() {
        createDirectory(resolvedScreenshotDir(), "截图目录");
        createDirectory(resolvedExportDir(), "导出目录");
        createDirectory(resolvedLogDir(), "日志目录");
        createDirectory(resolvedChromeUserDataDir(), "浏览器用户数据目录");
    }

    private void createDirectory(Path dir, String desc) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建" + desc + ": " + dir, e);
        }
    }

    public static class Chrome {
        /** 随包分发的浏览器可执行文件路径（Chrome for Testing headless shell）。 */
        private String binaryPath = "./browser/linux64/chrome-headless-shell";
        /** 随包分发的浏览器驱动路径（chromedriver），禁止联网下载。 */
        private String driverPath = "./browser/linux64/chromedriver";
        /** 是否以无头模式运行（headless shell 本身即无头，此项仅对完整 Chrome 生效）。 */
        private boolean headless = true;
        /** 浏览器用户数据目录（隔离于随包目录，不使用系统 Chrome 配置目录）。 */
        private String userDataDir = "./data/chrome-profile";
        /** 页面加载超时（秒）。 */
        private long pageLoadTimeoutSeconds = 60;
        /** 页面渲染/滚动后等待截图的时间（毫秒）。 */
        private long screenshotDelayMillis = 2000;

        public String getBinaryPath() {
            return binaryPath;
        }

        public void setBinaryPath(String binaryPath) {
            this.binaryPath = binaryPath;
        }

        public String getDriverPath() {
            return driverPath;
        }

        public void setDriverPath(String driverPath) {
            this.driverPath = driverPath;
        }

        public boolean isHeadless() {
            return headless;
        }

        public void setHeadless(boolean headless) {
            this.headless = headless;
        }

        public String getUserDataDir() {
            return userDataDir;
        }

        public void setUserDataDir(String userDataDir) {
            this.userDataDir = userDataDir;
        }

        public long getPageLoadTimeoutSeconds() {
            return pageLoadTimeoutSeconds;
        }

        public void setPageLoadTimeoutSeconds(long pageLoadTimeoutSeconds) {
            this.pageLoadTimeoutSeconds = pageLoadTimeoutSeconds;
        }

        public long getScreenshotDelayMillis() {
            return screenshotDelayMillis;
        }

        public void setScreenshotDelayMillis(long screenshotDelayMillis) {
            this.screenshotDelayMillis = screenshotDelayMillis;
        }
    }

    public static class Storage {
        /** 截图根目录（相对路径基于进程工作目录）。 */
        private String screenshotDir = "./data/screenshots";
        /** 导出（Excel/打包图片）根目录。 */
        private String exportDir = "./data/export";
        /** 日志根目录。 */
        private String logDir = "./logs";

        public String getScreenshotDir() {
            return screenshotDir;
        }

        public void setScreenshotDir(String screenshotDir) {
            this.screenshotDir = screenshotDir;
        }

        public String getExportDir() {
            return exportDir;
        }

        public void setExportDir(String exportDir) {
            this.exportDir = exportDir;
        }

        public String getLogDir() {
            return logDir;
        }

        public void setLogDir(String logDir) {
            this.logDir = logDir;
        }
    }
}
