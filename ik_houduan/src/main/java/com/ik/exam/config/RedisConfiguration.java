package com.ik.exam.config;


import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.redis.RedisVectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import redis.clients.jedis.JedisPooled;

@Configuration
public class RedisConfiguration {

    // 普通redis
    @Value("${spring.data.redis.host}")
    private String host;

    @Value("${spring.data.redis.port}")
    private int port;

    @Value("${spring.data.redis.password}")
    private String password;


    // 向量redis数据库   todo ： 配置向量数据库
    // private final String vectorRedisHost = "192.168.120.105";
    // private final String vectorRedisHost = "192.168.65.128";
    // private final String vectorRedisHost = "localhost";
    private final String vectorRedisHost = "114.215.203.18";

    private final int vectorRedisPort = 6380;
    private final String vectorRedisPassword = "";

    @Value("${vectorstore.redis.initialize-schema:true}")
    private boolean initializeSchema;

    @Value("${vectorstore.redis.index-name:hsl-index}")
    private String indexName;

    @Value("${vectorstore.redis.prefix:hsl-prefix}")
    private String prefix;

    // @Bean
    // public RedisChatMemoryRepository redisChatMemoryRepository() {
    //     return RedisChatMemoryRepository.builder()
    //             .password(password)
    //             .host(host)
    //             .port(port)
    //             .build();
    // }

    /**
     * 向量数据库连接工厂
     * @return
     */
    @Bean
    @Qualifier("vectorRedisConnectionFactory")
    public RedisConnectionFactory vectorRedisConnectionFactory() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(vectorRedisHost, vectorRedisPort);
        config.setPassword(vectorRedisPassword); // 注意：密码非空
        return new LettuceConnectionFactory(config);
    }

    @Bean(name = "vectorStore")
    public RedisVectorStore vectorStore(EmbeddingModel embeddingModel) {
        // 创建指向本地 Redis Stack 的 Jedis 连接
        JedisPooled jedisPooled = new JedisPooled(vectorRedisHost, vectorRedisPort);
        // 如果本地 Redis 有密码，用：new JedisPooled(redisHost, redisPort, "password");

        return RedisVectorStore.builder(jedisPooled, embeddingModel)
                .initializeSchema(initializeSchema)
                .indexName(indexName)
                .prefix(prefix)
                .build();
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String,Object> redisTemplate = new RedisTemplate<>();

        redisTemplate.setConnectionFactory(factory);

        StringRedisSerializer stringRedisSerializer = StringRedisSerializer.UTF_8;
        GenericJackson2JsonRedisSerializer jsonRedisSerializer = new GenericJackson2JsonRedisSerializer();

        redisTemplate.setKeySerializer(stringRedisSerializer);
        redisTemplate.setHashKeySerializer(stringRedisSerializer);
        redisTemplate.setValueSerializer(jsonRedisSerializer);
        redisTemplate.setHashValueSerializer(jsonRedisSerializer);

        return  redisTemplate;
    }
}