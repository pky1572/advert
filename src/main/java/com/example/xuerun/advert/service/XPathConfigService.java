package com.example.xuerun.advert.service;

import com.example.xuerun.advert.entity.Position;
import com.example.xuerun.advert.entity.Reptile;
import com.example.xuerun.advert.entity.Website;
import com.example.xuerun.advert.entity.dto.XPathSaveRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 把可视化取点生成的 XPath 保存到 position.region / position.scrollarea / reptile.divtitle。
 */
@Service
public class XPathConfigService {

    public static final String TARGET_REGION = "region";
    public static final String TARGET_SCROLLAREA = "scrollarea";
    public static final String TARGET_DIVTITLE = "divtitle";

    private static final int MAX_XPATH_LENGTH = 2000;

    @Autowired
    private PositionService positionService;

    @Autowired
    private ReptileService reptileService;

    @Autowired
    private WebsiteService websiteService;

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> save(XPathSaveRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("保存参数不能为空");
        }
        if (request.getWebsiteid() == null) {
            throw new IllegalArgumentException("请选择所属网站");
        }
        String target = request.getTarget();
        if (!TARGET_REGION.equals(target) && !TARGET_SCROLLAREA.equals(target)
                && !TARGET_DIVTITLE.equals(target)) {
            throw new IllegalArgumentException("保存目标不合法");
        }
        String xpath = request.getXpath() == null ? null : request.getXpath().trim();
        if (!StringUtils.hasText(xpath)) {
            throw new IllegalArgumentException("XPath 不能为空");
        }
        if (xpath.length() > MAX_XPATH_LENGTH) {
            throw new IllegalArgumentException("XPath 过长（超过 " + MAX_XPATH_LENGTH + " 字符）");
        }

        Website website = websiteService.queryById(request.getWebsiteid());
        if (website == null) {
            throw new IllegalArgumentException("网站不存在: " + request.getWebsiteid());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("target", target);
        result.put("xpath", xpath);
        result.put("websiteid", request.getWebsiteid());
        result.put("websitename", website.getWebsitename());

        if (TARGET_REGION.equals(target) || TARGET_SCROLLAREA.equals(target)) {
            savePosition(request, target, xpath, result);
        } else {
            saveReptile(request, xpath, result);
        }
        result.put("success", true);
        return result;
    }

    private void savePosition(XPathSaveRequest request, String target, String xpath,
                              Map<String, Object> result) {
        Position position;
        boolean created = false;
        if (request.getLocationid() != null) {
            position = positionService.queryById(request.getLocationid());
            if (position == null) {
                throw new IllegalArgumentException("定位记录不存在: " + request.getLocationid());
            }
            if (!request.getWebsiteid().equals(position.getWebsiteid())) {
                throw new IllegalArgumentException("定位记录不属于所选网站，无法保存");
            }
        } else {
            position = new Position();
            position.setWebsiteid(request.getWebsiteid());
            position.setLevel(StringUtils.hasText(request.getLevel()) ? request.getLevel().trim() : "手工");
            created = true;
        }

        if (TARGET_REGION.equals(target)) {
            position.setRegion(xpath);
            if (StringUtils.hasText(request.getLevel())) {
                position.setLevel(request.getLevel().trim());
            }
        } else {
            position.setScrollarea(xpath);
        }

        boolean ok = created ? positionService.insert(position) : positionService.update(position);
        if (!ok) {
            throw new IllegalStateException("保存定位失败");
        }
        result.put("locationid", position.getLocationid());
        result.put("created", created);
        result.put("message", "已保存到 position." + target);
    }

    private void saveReptile(XPathSaveRequest request, String xpath, Map<String, Object> result) {
        if (request.getLocationid() == null) {
            throw new IllegalArgumentException("保存 reptile.divtitle 前请先选择一个已存在的定位");
        }
        Position position = positionService.queryById(request.getLocationid());
        if (position == null) {
            throw new IllegalArgumentException("定位记录不存在: " + request.getLocationid());
        }
        if (!request.getWebsiteid().equals(position.getWebsiteid())) {
            throw new IllegalArgumentException("定位记录不属于所选网站，无法保存");
        }

        Reptile reptile = reptileService.queryByLocationid(request.getLocationid());
        boolean created = false;
        if (reptile == null) {
            reptile = new Reptile();
            reptile.setLocationid(request.getLocationid());
            reptile.setWebsiteid(request.getWebsiteid());
            reptile.setDivtitle(xpath);
            created = true;
        } else {
            reptile.setDivtitle(xpath);
        }

        boolean ok = created ? reptileService.insert(reptile) : reptileService.update(reptile);
        if (!ok) {
            throw new IllegalStateException("保存标题容器失败");
        }
        result.put("locationid", request.getLocationid());
        result.put("reptileid", reptile.getReptileid());
        result.put("created", created);
        result.put("message", "已保存到 reptile.divtitle");
    }
}
