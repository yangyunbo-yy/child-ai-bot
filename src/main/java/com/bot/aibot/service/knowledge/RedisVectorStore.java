package com.bot.aibot.service.knowledge;

import com.bot.aibot.model.KnowledgeEntry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisPooled;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Redis 向量存储 — 内存缓存 + Redis 持久化。
 * <p>
 * 搜索直接走内存（和 InMemoryVectorStore 一样快），
 * 写入同时持久化到 Redis（重启不丢数据）。
 * 不需要任何 Redis 模块（纯 KEY-VALUE 命令）。
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "rag.vector-store", havingValue = "redis")
public class RedisVectorStore implements VectorStore {

    private static final String KEY_PREFIX = "knowledge:";
    private static final String VEC_SUFFIX = ":v";
    private static final int VECTOR_DIM = 768;

    @Value("${rag.redis.uri:redis://localhost:6379}")
    private String redisUri;
    @Value("${rag.redis.username:}")
    private String redisUsername;
    @Value("${rag.redis.password:}")
    private String redisPassword;
    @Value("${rag.redis.db:0}")
    private int redisDb;

    // ─── 内存缓存（搜索直接走内存） ───
    private final Map<String, KnowledgeEntry> cache = new ConcurrentHashMap<>();
    private final Map<String, float[]> vectors = new ConcurrentHashMap<>();

    private JedisPooled jedis;
    private boolean available = false;

    @PostConstruct
    public void init() {
        try {
            var uri = new java.net.URI(redisUri);
            String host = uri.getHost() != null ? uri.getHost() : "localhost";
            int port = uri.getPort() > 0 ? uri.getPort() : 6379;

            String user = !redisUsername.isBlank() ? redisUsername
                    : (uri.getUserInfo() != null ? uri.getUserInfo().split(":", 2)[0] : null);
            String pass = !redisPassword.isBlank() ? redisPassword
                    : (uri.getUserInfo() != null && uri.getUserInfo().contains(":")
                    ? uri.getUserInfo().split(":", 2)[1] : null);
            int db = (uri.getPath() != null && uri.getPath().length() > 1)
                    ? Integer.parseInt(uri.getPath().substring(1)) : redisDb;

            var poolConfig = new ConnectionPoolConfig();
            poolConfig.setMaxTotal(8);

            if (pass != null && !pass.isBlank()) {
                var builder = DefaultJedisClientConfig.builder()
                        .connectionTimeoutMillis(5000)
                        .socketTimeoutMillis(5000)
                        .password(pass)
                        .database(db);
                if (user != null && !user.isBlank()) builder.user(user);
                jedis = new JedisPooled(poolConfig, new HostAndPort(host, port), builder.build());
            } else {
                jedis = new JedisPooled(host, port);
            }

            jedis.ping();
            available = true;
            // 启动时从 Redis 恢复到内存缓存
            loadFromRedis();
            log.info("RedisVectorStore ready: {} entries cached", cache.size());
        } catch (Exception e) {
            log.warn("Redis unavailable ({}), using in-memory only", e.getMessage());
            // 即使 Redis 挂了，内存缓存仍然可用
            available = false;
        }
    }

    @PreDestroy
    public void destroy() {
        if (jedis != null) try { jedis.close(); } catch (Exception ignored) {}
    }

    /** 从 Redis 恢复到内存缓存（启动时调用） */
    private void loadFromRedis() {
        long start = System.currentTimeMillis();
        for (String key : jedis.keys(KEY_PREFIX + "*")) {
            if (key.endsWith(VEC_SUFFIX)) continue;
            Map<String, String> fields = jedis.hgetAll(key);
            String id = fields.get("id");
            if (id == null) continue;
            cache.put(id, fromMap(id, fields));

            byte[] vecBytes = jedis.get((key + VEC_SUFFIX).getBytes());
            if (vecBytes != null) {
                vectors.put(id, toFloatArray(vecBytes));
            }
        }
        log.info("Redis cache loaded: {} entries in {}ms", cache.size(), System.currentTimeMillis() - start);
    }

    // ─────────────────── 存储（写入内存 + Redis） ───────────────────

    @Override
    public void store(KnowledgeEntry entry, float[] embedding) {
        cache.put(entry.getId(), entry);
        if (embedding != null) vectors.put(entry.getId(), embedding);
        if (!available) return;
        try {
            jedis.hset(KEY_PREFIX + entry.getId(), toMap(entry));
            if (embedding != null) {
                jedis.set((KEY_PREFIX + entry.getId() + VEC_SUFFIX).getBytes(), toByteArray(embedding));
            }
        } catch (Exception e) {
            log.warn("Redis store failed: {}", e.getMessage());
        }
    }

    @Override
    public void store(KnowledgeEntry entry) {
        store(entry, vectors.get(entry.getId()));
    }

    @Override
    public void storeAll(List<KnowledgeEntry> entryList, List<float[]> embeddings) {
        for (int i = 0; i < entryList.size(); i++) {
            store(entryList.get(i), i < embeddings.size() ? embeddings.get(i) : null);
        }
        log.info("Redis: stored {} entries", entryList.size());
    }

    @Override
    public void storeAll(List<KnowledgeEntry> entryList) {
        for (var e : entryList) store(e);
        log.info("Redis: stored {} entries", entryList.size());
    }

    // ─────────────────── 搜索（直接走内存，零网络开销） ───────────────────

    @Override
    public List<ScoredResult> search(float[] queryVector, int topK, String ageGroup) {
        int ageHigh = "2-4".equals(ageGroup) ? 4 : ("5-7".equals(ageGroup) ? 7 : 99);
        int ageLow = "2-4".equals(ageGroup) ? 2 : ("5-7".equals(ageGroup) ? 5 : 0);

        return cache.values().stream()
                .filter(e -> e.getAgeMin() <= ageHigh && e.getAgeMax() >= ageLow)
                .map(e -> {
                    float[] v = vectors.get(e.getId());
                    double score = v != null ? cosineSimilarity(queryVector, v) : 0;
                    return new ScoredResult(e, score);
                })
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(topK)
                .collect(Collectors.toList());
    }

    @Override
    public List<KnowledgeEntry> getAllEntries() {
        return List.copyOf(cache.values());
    }

    @Override
    public void delete(String entryId) {
        cache.remove(entryId);
        vectors.remove(entryId);
        if (!available) return;
        try {
            jedis.del(KEY_PREFIX + entryId);
            jedis.del(KEY_PREFIX + entryId + VEC_SUFFIX);
        } catch (Exception ignored) {}
    }

    @Override
    public int size() { return cache.size(); }

    @Override
    public void clear() {
        cache.clear();
        vectors.clear();
        if (!available) return;
        try {
            for (var key : jedis.keys(KEY_PREFIX + "*")) jedis.del(key);
        } catch (Exception ignored) {}
    }

    @Override
    public Optional<KnowledgeEntry> getEntry(String entryId) {
        return Optional.ofNullable(cache.get(entryId));
    }

    // ─────────────────── 序列化 / 反序列化 ───────────────────

    private Map<String, String> toMap(KnowledgeEntry e) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("id", e.getId() == null ? UUID.randomUUID().toString() : e.getId());
        map.put("topic", nvl(e.getTopic()));
        map.put("subTopic", nvl(e.getSubTopic()));
        map.put("ageMin", String.valueOf(e.getAgeMin()));
        map.put("ageMax", String.valueOf(e.getAgeMax()));
        map.put("difficulty", nvl(e.getDifficulty()));
        map.put("contentZh", nvl(e.getContentZh()));
        map.put("contentEn", nvl(e.getContentEn()));
        map.put("combinedContent", nvl(e.getCombinedContent()));
        map.put("exampleSentence", nvl(e.getExampleSentence()));
        map.put("tags", e.getTags() != null ? String.join(",", e.getTags()) : "");
        return map;
    }

    private KnowledgeEntry fromMap(String id, Map<String, String> fields) {
        return KnowledgeEntry.builder()
                .id(id)
                .topic(fields.getOrDefault("topic", ""))
                .subTopic(fields.getOrDefault("subTopic", ""))
                .ageMin(intOrDefault(fields.get("ageMin"), 2))
                .ageMax(intOrDefault(fields.get("ageMax"), 7))
                .difficulty(fields.getOrDefault("difficulty", "BEGINNER"))
                .contentZh(fields.getOrDefault("contentZh", ""))
                .contentEn(fields.getOrDefault("contentEn", ""))
                .combinedContent(fields.getOrDefault("combinedContent", ""))
                .exampleSentence(fields.getOrDefault("exampleSentence", ""))
                .tags(fields.containsKey("tags") && !fields.get("tags").isBlank()
                        ? List.of(fields.get("tags").split(",")) : List.of())
                .createdAt(LocalDateTime.now())
                .build();
    }

    private String nvl(String s) { return s == null ? "" : s; }
    private int intOrDefault(String v, int def) {
        if (v == null || v.isBlank()) return def;
        try { return Integer.parseInt(v.trim()); } catch (Exception e) { return def; }
    }

    private byte[] toByteArray(float[] vec) {
        ByteBuffer bb = ByteBuffer.allocate(vec.length * 4);
        bb.order(ByteOrder.LITTLE_ENDIAN);
        bb.asFloatBuffer().put(vec);
        return bb.array();
    }

    private float[] toFloatArray(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return new float[0];
        ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        float[] vec = new float[bytes.length / 4];
        bb.asFloatBuffer().get(vec);
        return vec;
    }

    private double cosineSimilarity(float[] a, float[] b) {
        if (a == null || b == null || a.length == 0) return 0;
        double dot = 0, normA = 0, normB = 0;
        int len = Math.min(a.length, b.length);
        for (int i = 0; i < len; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0 ? 0 : dot / denom;
    }
}
