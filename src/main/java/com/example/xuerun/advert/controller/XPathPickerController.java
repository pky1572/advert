package com.example.xuerun.advert.controller;

import com.example.xuerun.advert.entity.Website;
import com.example.xuerun.advert.service.WebsiteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 可视化 XPath 取点页面。
 */
@Controller
@RequestMapping("/xpath")
public class XPathPickerController {

    @Autowired
    private WebsiteService websiteService;

    @GetMapping({"", "/"})
    public String page(Model model) {
        List<Website> websiteList = websiteService.queryAotomatic(1);
        model.addAttribute("websiteList", websiteList);
        return "advert/xpath";
    }
}
