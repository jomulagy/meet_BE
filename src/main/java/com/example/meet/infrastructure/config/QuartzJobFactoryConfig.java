package com.example.meet.infrastructure.config;

import org.quartz.spi.TriggerFiredBundle;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.autoconfigure.quartz.SchedulerFactoryBeanCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SpringBeanJobFactory;

@Configuration
public class QuartzJobFactoryConfig {
    @Bean
    SchedulerFactoryBeanCustomizer quartzJobFactoryCustomizer(AutowireCapableBeanFactory beanFactory) {
        return schedulerFactory -> schedulerFactory.setJobFactory(new SpringBeanJobFactory() {
            @Override
            protected Object createJobInstance(TriggerFiredBundle bundle) throws Exception {
                return beanFactory.autowire(bundle.getJobDetail().getJobClass(),
                        AutowireCapableBeanFactory.AUTOWIRE_CONSTRUCTOR, true);
            }
        });
    }
}
