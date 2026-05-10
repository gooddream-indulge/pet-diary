package com.hmdp.mq;

import com.hmdp.config.RabbitMqConfig;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.service.IVoucherOrderService;
import com.hmdp.utils.RedisConstants;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class VoucherOrderListener {

    @Resource
    private IVoucherOrderService voucherOrderService;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @RabbitListener(queues = RabbitMqConfig.SECKILL_ORDER_QUEUE)
    public void listenSeckillOrder(VoucherOrder voucherOrder) {
        // 1) 从消息体提取订单关键信息
        Long orderId = voucherOrder.getId();
        Long userId = voucherOrder.getUserId();

        // 2) 基于 orderId 做消费幂等：同一条消息只允许被“有效处理”一次
        // key 不存在 -> 当前消费者获得处理资格（写入 CONSUMING）
        // key 已存在 -> 说明正在处理或已处理，直接忽略重复消息
        String idempotentKey = RedisConstants.SECKILL_ORDER_IDEMPOTENT_KEY + orderId;
        Boolean accepted = stringRedisTemplate.opsForValue().setIfAbsent(
                idempotentKey,
                "CONSUMING",
                RedisConstants.SECKILL_ORDER_IDEMPOTENT_TTL_MINUTES,
                TimeUnit.MINUTES
        );
        if (Boolean.FALSE.equals(accepted)) {
            log.info("重复消息已忽略，orderId={}", orderId);
            return;
        }
        log.info("线程 [{}] 利用redis的SETNX做幂等通过，开始准备处理订单消息，orderId={}", Thread.currentThread().getName(), orderId);

        // 3) 基于 userId 加分布式锁，避免同一用户并发创建订单
        RLock lock = redissonClient.getLock("lock:order:" + userId);
        boolean isLock = lock.tryLock();
        if (!isLock) {
            // 锁获取失败，释放幂等占位，让消息后续可重试
            stringRedisTemplate.delete(idempotentKey);
            throw new IllegalStateException("用户下单锁获取失败，等待重试");
        }
        try {
            // 4) 执行业务：校验一人一单、扣减库存、保存订单
            voucherOrderService.createVoucherOrder(voucherOrder);
            log.info("线程 [{}] 得到Redisson锁，开始在数据库处理订单消息，orderId={}", Thread.currentThread().getName(), orderId);
            // 5) 业务完成后标记 DONE，并延长 TTL，后续重复消息直接跳过
            stringRedisTemplate.opsForValue().set(
                    idempotentKey,
                    "DONE",
                    RedisConstants.SECKILL_ORDER_DONE_TTL_HOURS,
                    TimeUnit.HOURS
            );
        } catch (Exception e) {
            // 6) 业务异常时删除幂等标记，避免卡在 CONSUMING 状态；抛出异常触发 MQ 重试
            stringRedisTemplate.delete(idempotentKey);
            throw e;
        } finally {
            // 7) 无论成功失败都释放分布式锁
            lock.unlock();
        }
    }
}

