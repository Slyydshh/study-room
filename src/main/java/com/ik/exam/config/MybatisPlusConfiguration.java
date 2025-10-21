package com.ik.exam.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;


@Configuration
@MapperScan("com.ik.exam.mapper")
public class MybatisPlusConfiguration {

}