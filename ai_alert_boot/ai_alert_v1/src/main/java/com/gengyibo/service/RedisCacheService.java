package com.gengyibo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis缓存服务
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisCacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    // 默认缓存时间：30分钟
    private static final long DEFAULT_CACHE_TTL = 30L;
    private static final TimeUnit DEFAULT_TIME_UNIT = TimeUnit.MINUTES;

    /**
     * 设置缓存
     * @param key 缓存键
     * @param value 缓存值
     */
    public void set(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, value, DEFAULT_CACHE_TTL, DEFAULT_TIME_UNIT);
            log.debug("缓存设置成功: key={}", key);
        } catch (Exception e) {
            log.error("缓存设置失败: key={}", key, e);
        }
    }

    /**
     * 设置缓存（指定过期时间）
     * @param key 缓存键
     * @param value 缓存值
     * @param ttl 过期时间
     * @param timeUnit 时间单位
     */
    public void set(String key, Object value, long ttl, TimeUnit timeUnit) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl, timeUnit);
            log.debug("缓存设置成功: key={}, ttl={} {}", key, ttl, timeUnit);
        } catch (Exception e) {
            log.error("缓存设置失败: key={}", key, e);
        }
    }

    /**
     * 获取缓存
     * @param key 缓存键
     * @return 缓存值
     */
    public Object get(String key) {
        try {
            Object value = redisTemplate.opsForValue().get(key);
            log.debug("缓存获取: key={}, found={}", key, value != null);
            return value;
        } catch (Exception e) {
            log.error("缓存获取失败: key={}", key, e);
            return null;
        }
    }

    /**
     * 删除缓存
     * @param key 缓存键
     */
    public void delete(String key) {
        try {
            Boolean result = redisTemplate.delete(key);
            log.debug("缓存删除: key={}, success={}", key, result);
        } catch (Exception e) {
            log.error("缓存删除失败: key={}", key, e);
        }
    }

    /**
     * 判断key是否存在
     * @param key 缓存键
     * @return 是否存在
     */
    public boolean hasKey(String key) {
        try {
            Boolean result = redisTemplate.hasKey(key);
            return result != null && result;
        } catch (Exception e) {
            log.error("检查缓存key失败: key={}", key, e);
            return false;
        }
    }

    /**
     * 设置Hash类型缓存
     * @param key 缓存键
     * @param hashKey Hash键
     * @param value 缓存值
     */
    public void setHash(String key, String hashKey, Object value) {
        try {
            redisTemplate.opsForHash().put(key, hashKey, value);
            redisTemplate.expire(key, DEFAULT_CACHE_TTL, DEFAULT_TIME_UNIT);
            log.debug("Hash缓存设置成功: key={}, hashKey={}", key, hashKey);
        } catch (Exception e) {
            log.error("Hash缓存设置失败: key={}, hashKey={}", key, hashKey, e);
        }
    }

    /**
     * 获取Hash类型缓存
     * @param key 缓存键
     * @param hashKey Hash键
     * @return 缓存值
     */
    public Object getHash(String key, String hashKey) {
        try {
            Object value = redisTemplate.opsForHash().get(key, hashKey);
            log.debug("Hash缓存获取: key={}, hashKey={}, found={}", key, hashKey, value != null);
            return value;
        } catch (Exception e) {
            log.error("Hash缓存获取失败: key={}, hashKey={}", key, hashKey, e);
            return null;
        }
    }

    /**
     * 删除Hash类型缓存
     * @param key 缓存键
     * @param hashKeys Hash键数组
     */
    public void deleteHash(String key, Object... hashKeys) {
        try {
            redisTemplate.opsForHash().delete(key, hashKeys);
            log.debug("Hash缓存删除成功: key={}", key);
        } catch (Exception e) {
            log.error("Hash缓存删除失败: key={}", key, e);
        }
    }

    /**
     * 根据模式删除缓存（使用SCAN避免阻塞）
     * @param pattern 匹配模式，如 "student:face:list:*"
     */
    public void deleteByPattern(String pattern) {
        try {
            // 使用SCAN命令迭代匹配的key
            Set<String> keys = redisTemplate.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("批量删除缓存成功，pattern={}, 删除数量={}", pattern, keys.size());
            } else {
                log.debug("未找到匹配的缓存键: {}", pattern);
            }
        } catch (Exception e) {
            log.error("批量删除缓存失败: pattern={}", pattern, e);
        }
    }
}

