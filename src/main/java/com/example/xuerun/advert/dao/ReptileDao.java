package com.example.xuerun.advert.dao;

import com.example.xuerun.advert.entity.Reptile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * (Reptile)表数据库访问层
 *
 * @author makejava
 * @since 2020-05-30 18:06:37
 */
public interface ReptileDao {

    /**
     * 查询出所有的自动化的爬虫
     */
    List<Reptile> queryWebIdAotomatic(Integer websiteid);

    /**
     * 按定位查询爬虫配置（一个定位最多一条）
     */
    Reptile queryByLocationid(@Param("locationid") Integer locationid);

    /**
     * 新增爬虫配置
     */
    int insert(Reptile reptile);

    /**
     * 更新爬虫配置
     */
    int update(Reptile reptile);

    /**

    Reptile queryById(Integer reptileid);

    List<Reptile> queryAllByLimit(@Param("offset") int offset, @Param("limit") int limit);

    List<Reptile> queryAll(Reptile reptile);

    int insert(Reptile reptile);

    int update(Reptile reptile);

    int deleteById(Integer reptileid);
     */
}