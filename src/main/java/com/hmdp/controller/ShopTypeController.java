package com.hmdp.controller;


import com.hmdp.dto.Result;
import com.hmdp.entity.ShopType;
import com.hmdp.service.IShopTypeService;
import com.hmdp.service.impl.ShopTypeServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/shop-type")
public class ShopTypeController {
    @Resource
    private IShopTypeService typeService;
    //获取所有商铺类型，这里用mysql查询
//    @GetMapping("list")
//    public Result queryTypeList() {
//        List<ShopType> typeList = typeService
//                .query().orderByAsc("sort").list();
//        return Result.ok(typeList);
//    }

    //获取所有商铺类型，这里用redis查询，但要注意如果你需要更改店铺种类数据，请记得删除redis缓存，或者给redis设置一个过期时间，这里设置24h
    @Autowired
    private ShopTypeServiceImpl shopTypeService;
    @GetMapping("list")
    public Result queryTypeList() {
        List<ShopType> typeList = shopTypeService.queryTypeList();
        return Result.ok(typeList);
    }

}
