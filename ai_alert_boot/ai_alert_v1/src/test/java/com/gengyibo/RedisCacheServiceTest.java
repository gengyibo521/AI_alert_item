package com.gengyibo;

import com.gengyibo.service.RedisCacheService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Redis缓存服务测试
 */
@SpringBootTest
public class RedisCacheServiceTest {

    @Autowired
    private RedisCacheService redisCacheService;

    @Test
    public void testSetAndGet() {
        String key = "test:key:1";
        String value = "test value";
        
        // 设置缓存
        redisCacheService.set(key, value);
        
        // 获取缓存
        Object cached = redisCacheService.get(key);
        assertNotNull(cached);
        assertEquals(value, cached.toString());
        
        // 清理
        redisCacheService.delete(key);
    }

    @Test
    public void testSetWithTTL() {
        String key = "test:key:ttl";
        String value = "temporary value";
        
        // 设置带过期时间的缓存（2秒）
        redisCacheService.set(key, value, 2, TimeUnit.SECONDS);
        
        // 立即获取应该存在
        Object cached = redisCacheService.get(key);
        assertNotNull(cached);
        
        // 等待3秒后应该过期
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        Object expired = redisCacheService.get(key);
        assertNull(expired);
    }

    @Test
    public void testHasKey() {
        String key = "test:key:exists";
        String value = "test";
        
        // 设置缓存
        redisCacheService.set(key, value);
        
        // 检查key是否存在
        assertTrue(redisCacheService.hasKey(key));
        
        // 删除后检查
        redisCacheService.delete(key);
        assertFalse(redisCacheService.hasKey(key));
    }

    @Test
    public void testHashOperations() {
        String key = "test:hash:1";
        String hashKey = "field1";
        String value = "hash value";
        
        // 设置Hash
        redisCacheService.setHash(key, hashKey, value);
        
        // 获取Hash
        Object cached = redisCacheService.getHash(key, hashKey);
        assertNotNull(cached);
        assertEquals(value, cached.toString());
        
        // 删除Hash字段
        redisCacheService.deleteHash(key, hashKey);
        Object deleted = redisCacheService.getHash(key, hashKey);
        assertNull(deleted);
    }

    @Test
    public void testCacheObject() {
        String key = "test:object:1";
        
        // 创建一个测试对象
        TestObject obj = new TestObject();
        obj.setId(1L);
        obj.setName("Test Name");
        obj.setValue("Test Value");
        
        // 缓存对象
        redisCacheService.set(key, obj);
        
        // 获取对象
        Object cached = redisCacheService.get(key);
        assertNotNull(cached);
        assertTrue(cached instanceof TestObject);
        
        TestObject cachedObj = (TestObject) cached;
        assertEquals(obj.getId(), cachedObj.getId());
        assertEquals(obj.getName(), cachedObj.getName());
        assertEquals(obj.getValue(), cachedObj.getValue());
        
        // 清理
        redisCacheService.delete(key);
    }

    @Test
    public void testDeleteByPattern() {
        // 设置多个匹配的key
        redisCacheService.set("student:face:list:page_1_size_10", "data1");
        redisCacheService.set("student:face:list:page_2_size_10", "data2");
        redisCacheService.set("student:face:list:page_1_size_20", "data3");
        redisCacheService.set("other:key", "other_data");
        
        // 验证key存在
        assertTrue(redisCacheService.hasKey("student:face:list:page_1_size_10"));
        assertTrue(redisCacheService.hasKey("student:face:list:page_2_size_10"));
        assertTrue(redisCacheService.hasKey("student:face:list:page_1_size_20"));
        assertTrue(redisCacheService.hasKey("other:key"));
        
        // 根据模式删除
        redisCacheService.deleteByPattern("student:face:list:*");
        
        // 验证匹配的key已被删除
        assertFalse(redisCacheService.hasKey("student:face:list:page_1_size_10"));
        assertFalse(redisCacheService.hasKey("student:face:list:page_2_size_10"));
        assertFalse(redisCacheService.hasKey("student:face:list:page_1_size_20"));
        
        // 验证不匹配的key仍然存在
        assertTrue(redisCacheService.hasKey("other:key"));
        
        // 清理
        redisCacheService.delete("other:key");
    }

    /**
     * 测试对象类
     */
    static class TestObject {
        private Long id;
        private String name;
        private String value;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }
}
