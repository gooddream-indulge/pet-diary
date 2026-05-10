package com.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.entity.ShopType;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.IShopTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.hmdp.utils.RedisConstants.*;

@Slf4j
@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<ShopType> queryTypeList() {
        // 1.从 Redis 查询商铺类型缓存
        String key = CACHE_SHOP_TYPE_KEY;
        String json = stringRedisTemplate.opsForValue().get(key);
        
        // 2.判断是否存在
        if (StrUtil.isNotBlank(json)) {
            // 3.存在，直接返回
            log.info("从 Redis 缓存中获取商铺类型列表");
            return JSONUtil.toList(json, ShopType.class);
        }
        
        // 4.不存在，查询数据库
        log.debug("从数据库中查询商铺类型列表");
        List<ShopType> typeList = query().orderByAsc("sort").list();
        
        // 5.数据库中不存在，返回空
        if (typeList == null || typeList.isEmpty()) {
            return typeList;
        }
        
        // 6.存在，写入 Redis
        String cacheJson = JSONUtil.toJsonStr(typeList);
        stringRedisTemplate.opsForValue().set(key, cacheJson);
        stringRedisTemplate.expire(key, CACHE_SHOP_TYPE_TTL, TimeUnit.HOURS);
        log.debug("商铺类型列表已存入 Redis 缓存");
        
        // 7.返回
        return typeList;
    }
}
