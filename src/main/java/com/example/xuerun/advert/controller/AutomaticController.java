package com.example.xuerun.advert.controller;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.example.xuerun.advert.config.AppProperties;
import com.example.xuerun.advert.entity.*;
import com.example.xuerun.advert.entity.vo.Excle;
import com.example.xuerun.advert.service.*;
import com.example.xuerun.advert.util.AutomaticOpenChrome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Controller("controller")
public class AutomaticController {

    private static final Logger logger = LoggerFactory.getLogger(AutomaticController.class);

    @Resource
    private PositionService positionService;
    @Resource
    private ModelService modelService;
    @Resource
    private PictureService pictureService;
    @Resource
    private ReptileService reptileService;
    @Resource
    private RoleService roleService;
    @Resource
    private WebsiteService websiteService;
    @Resource
    private AutomaticOpenChrome automaticOpenChrome;
    @Resource
    private AppProperties appProperties;

    @RequestMapping(value = "/", method = RequestMethod.GET)
    public String index() {
        return "index";
    }

    @RequestMapping(value = "/screenshot", method = RequestMethod.GET)
    public String screenshot(Model model) {
        if (screenshotol()) {
            model.addAttribute("info", "成功");
        } else {
            model.addAttribute("info", "截图操作出错");
        }
        return "advert/result";
    }

    public boolean screenshotol() {
        logger.info("{}截图开始", outdata());
        try {
            AutomaticScreenshot(1);
        } catch (Exception e) {
            logger.error("{}截图出错", outdata(), e);
            return false;
        }
        logger.info("{}截图完成", outdata());
        return true;
    }

    /**
     * 输出 excle
     */
    @RequestMapping(value = "/pictureExcle", method = RequestMethod.GET)
    public String pictureExcle(Model model) {
        String result = pictureExcleol();
        if (StringUtils.isEmpty(result)) {
            model.addAttribute("info", "执行出错");
        } else {
            model.addAttribute("info", result);
        }
        return "advert/result";
    }

    public String pictureExcleol() {
        logger.info("{}excle输出开始", outdata());
        List<Picture> pictureList = pictureService.queryAllPicture(1);
        simpleWrite(data(pictureList));
        logger.info("{}excle输出完成", outdata());
        return "成功";
    }

    private List<Excle> data(List<Picture> pictureList) {
        Date dt = new Date();
        String data = new SimpleDateFormat("yyyyMMdd").format(dt);

        // 导出目录完全由外部配置指定（app.storage.export-dir）
        Path exportDir = appProperties.resolvedExportDir().resolve(data);
        try {
            Files.createDirectories(exportDir);
        } catch (Exception e) {
            logger.error("创建导出目录失败: {}", exportDir, e);
        }

        List<Excle> list = new ArrayList<>();
        for (Picture picture : pictureList) {
            Excle excle = new Excle();
            excle.setArticleurl(picture.getArticleurl());
            excle.setCreatetime(picture.getCreatetime());
            excle.setLevel(picture.getLevel());
            excle.setModelname(picture.getModelname());
            excle.setTitle(picture.getTitle());
            excle.setWebsitename(picture.getWebsitename());
            copy(picture.getPictreurl(), exportDir, picture);
            list.add(excle);
        }
        return list;
    }

    private void copy(String sourcePath, Path exportDir, Picture picture) {
        if (!StringUtils.hasText(sourcePath)) {
            return;
        }
        Path source = AppProperties.resolve(sourcePath);
        if (!Files.isRegularFile(source)) {
            logger.warn("截图文件不存在，跳过导出: {}", source);
            return;
        }
        String fileName = safeName(picture.getTitle());
        if (!StringUtils.hasText(fileName)) {
            fileName = "picture_" + picture.getPictreid();
        }
        Path target = exportDir.resolve(fileName + "_" + picture.getPictreid() + ".png");
        try {
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            logger.info("{}复制完成", target);
        } catch (Exception e) {
            logger.error("复制截图失败: {} -> {}", source, target, e);
        }
    }

    private String safeName(String name) {
        if (name == null) {
            return null;
        }
        return name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    public void simpleWrite(List<Excle> excleList) {
        Path exportDir = appProperties.resolvedExportDir();
        try {
            Files.createDirectories(exportDir);
        } catch (Exception e) {
            logger.error("创建导出目录失败: {}", exportDir, e);
        }
        String fileName = exportDir.resolve("导出模板" + System.currentTimeMillis() + ".xlsx").toString();
        ExcelWriter excelWriter = EasyExcel.write(fileName, Excle.class).build();
        WriteSheet writeSheet = EasyExcel.writerSheet("模板").build();
        excelWriter.write(excleList, writeSheet);
        excelWriter.finish();
        logger.info("excel 已导出: {}", fileName);
    }

    public void AutomaticScreenshot(Integer setupid) {
        /*查出规则,设置,车型，网站*/
        List<Role> roleList = roleService.queryAotomatic(1);
        List<Brand> brandList = modelService.queryAotomatic(1);
        List<Website> websiteList = websiteService.queryAotomatic(1);
        /*自动循环打开网址，并截图*/
        for (Website website : websiteList) {
            //获取此页面的定位元素与滚动元素
            List<Position> positionList = positionService.queryWebIdAotomatic(website.getWebsiteid());
            //获取这个网址固定位置的数据
            List<Reptile> reptileList = reptileService.queryWebIdAotomatic(website.getWebsiteid());
            List<Picture> pictureList = automaticOpenChrome.OpenChrome(website, positionList, reptileList);
            if (ObjectUtils.isEmpty(pictureList)) {
                continue;
            }
            for (Picture picture : pictureList) {
                picture.setState(2);
                picture.setModelname("未归类");
                for (Role role : roleList) {
                    if (role.getRoletitle() != null && picture.getTitle() != null
                            && picture.getTitle().contains(role.getRoletitle())) {
                        picture.setModelname(role.getModelname());
                        picture.setState(1);
                        break;
                    }
                }
            }
            pictureService.insertBatch(pictureList);
        }
    }

    public String outdata() {
        Date dt = new Date();
        SimpleDateFormat sdf1 = new SimpleDateFormat("yyyyMMddHHmm");
        return sdf1.format(dt);
    }
}
