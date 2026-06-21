package com.sky.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;
import springfox.documentation.spring.web.plugins.WebMvcRequestHandlerProvider;

import java.lang.reflect.Field;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 修复 Springfox 3.0.0 在 Spring Boot 2.6+ 上的启动 NPE 问题。
 * Spring Boot 2.6+ 默认使用 PathPatternParser，而 Springfox 3.0.0 无法处理
 * 使用了 PathPatternParser 的 RequestMappingInfo，导致启动时抛出
 * NullPointerException。该类通过过滤掉使用 PathPatternParser 的 handler mapping
 * 来规避此问题。
 */
@Configuration
public class SpringfoxHandlerProviderBeanPostProcessor implements BeanPostProcessor {

    /**
     * 在 bean 初始化后进行后置处理，针对 Springfox 的 WebMvcRequestHandlerProvider
     * 过滤掉使用 PathPatternParser 的 handler mapping。
     *
     * @param bean     待处理的 bean 对象
     * @param beanName bean 的名称
     * @return 处理后的 bean 对象
     * @throws BeansException 处理过程中发生的异常
     */
    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof WebMvcRequestHandlerProvider) {
            customizeSpringfoxHandlerMappings(getHandlerMappings(bean));
        }
        return bean;
    }

    /**
     * 过滤 handler mapping 列表，仅保留未使用 PathPatternParser 的映射。
     *
     * @param mappings 待过滤的 handler mapping 列表
     * @param <T>      RequestMappingInfoHandlerMapping 的子类型
     */
    private <T extends RequestMappingInfoHandlerMapping> void customizeSpringfoxHandlerMappings(List<T> mappings) {
        List<T> copy = mappings.stream()
                .filter(mapping -> mapping.getPatternParser() == null)
                .collect(Collectors.toList());
        mappings.clear();
        mappings.addAll(copy);
    }

    /**
     * 通过反射获取 WebMvcRequestHandlerProvider 中的 handlerMappings 字段。
     *
     * @param bean WebMvcRequestHandlerProvider bean 对象
     * @return handler mapping 列表
     */
    @SuppressWarnings("unchecked")
    private List<RequestMappingInfoHandlerMapping> getHandlerMappings(Object bean) {
        try {
            Field field = ReflectionUtils.findField(bean.getClass(), "handlerMappings");
            field.setAccessible(true);
            return (List<RequestMappingInfoHandlerMapping>) field.get(bean);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
