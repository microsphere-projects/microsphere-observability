/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.microsphere.observability.logging.log4j2.spring.boot.autoconfigure;

import io.microsphere.logging.log4j2.appender.InMemoryAppender;
import io.microsphere.observability.logging.log4j2.DynamicLayout;
import io.microsphere.observability.logging.log4j2.spring.boot.Log4j2KafkaAppenderProperties;
import io.microsphere.observability.logging.log4j2.spring.boot.condition.ConditionalOnLog4j2Available;
import io.microsphere.observability.logging.log4j2.spring.boot.listener.AddingInMemoryAppenderListener;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.mom.kafka.KafkaAppender;
import org.apache.logging.log4j.core.appender.mom.kafka.KafkaAppender.Builder;
import org.apache.logging.log4j.core.config.Property;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.boot.context.logging.LoggingApplicationListener;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.logging.log4j2.Log4J2LoggingSystem;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;

import java.io.Serializable;
import java.util.Map;

import static io.microsphere.logging.log4j2.appender.InMemoryAppender.findInMemoryAppender;
import static io.microsphere.logging.log4j2.util.Log4j2Utils.addAppenderForAllLoggers;
import static io.microsphere.logging.log4j2.util.Log4j2Utils.getLoggerContext;
import static io.microsphere.observability.logging.log4j2.spring.boot.Log4j2KafkaAppenderProperties.PREFIX;
import static io.microsphere.spring.beans.BeanUtils.getBeanIfAvailable;
import static org.apache.logging.log4j.core.config.Property.createProperty;
import static org.apache.logging.log4j.core.layout.PatternLayout.newBuilder;
import static org.springframework.util.StringUtils.hasText;

/**
 * Log4j2 Auto-Configuration
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Log4J2LoggingSystem
 * @see LoggingApplicationListener
 * @see KafkaAppender
 * @see KafkaAutoConfiguration
 * @since 1.0.0
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnLog4j2Available
@Import(value = {
        Log4j2AutoConfiguration.KafkaAppenderConfiguration.class
})
public class Log4j2AutoConfiguration {

    /**
     * The configuration class for {@link KafkaAppender}
     *
     * @see AddingInMemoryAppenderListener
     */
    @ConditionalOnClass(name = "org.apache.kafka.clients.KafkaClient")
    @ConditionalOnProperty(prefix = PREFIX, name = "properties.bootstrap.servers")
    @EnableConfigurationProperties(Log4j2KafkaAppenderProperties.class)
    class KafkaAppenderConfiguration {

        private final Log4j2KafkaAppenderProperties kafkaAppenderProperties;

        public KafkaAppenderConfiguration(Log4j2KafkaAppenderProperties kafkaAppenderProperties) {
            this.kafkaAppenderProperties = kafkaAppenderProperties;
        }

        @Bean(initMethod = "start", destroyMethod = "stop")
        public KafkaAppender kafkaAppender(ConfigurableApplicationContext context) {
            KafkaAppender kafkaAppender = buildKafkaAppender(context);
            initializeKafkaAppender(kafkaAppender);
            return kafkaAppender;
        }

        @EventListener(ApplicationStartedEvent.class)
        public void onApplicationStartedEvent(ApplicationStartedEvent event) {
            ConfigurableApplicationContext context = event.getApplicationContext();
            KafkaAppender kafkaAppender = context.getBean(KafkaAppender.class);
            initializeKafkaAppender(kafkaAppender);
        }

        private void initializeKafkaAppender(KafkaAppender kafkaAppender) {
            InMemoryAppender inMemoryAppender = findInMemoryAppender();
            if (inMemoryAppender != null) {
                inMemoryAppender.transfer(kafkaAppender);
            }
            addAppenderForAllLoggers(kafkaAppender);
        }

        private KafkaAppender buildKafkaAppender(ConfigurableApplicationContext context) {
            LoggerContext loggerContext = getLoggerContext();
            Log4j2KafkaAppenderProperties properties = this.kafkaAppenderProperties;

            Builder builder = KafkaAppender.newBuilder()
                    .setName(properties.getName())
                    .setIgnoreExceptions(properties.isIgnoreExceptions())
                    .setKey(properties.getKey())
                    .setSyncSend(properties.isSyncSend())
                    .setSendEventTimestamp(properties.isSendEventTimestamp())
                    .setTopic(properties.getTopic())
                    .setLayout(getLayout(loggerContext, context))
                    .setFilter(getFilter(context))
                    .setPropertyArray(getProperties())
                    .setConfiguration(loggerContext.getConfiguration());

            return builder.build();
        }

        Layout<? extends Serializable> getLayout(LoggerContext loggerContext,
                                                 ConfigurableApplicationContext context) {
            String layoutBeanName = this.kafkaAppenderProperties.getLayout();
            Layout layout = null;
            // First, try to use Spring Bean
            if (hasText(layoutBeanName)) {
                layout = getBeanIfAvailable(context, layoutBeanName, Layout.class);
            }

            if (layout == null) {
                // Second, try to use the pattern
                String patternLayout = this.kafkaAppenderProperties.getPatternLayout();
                if (hasText(patternLayout)) {
                    layout = newBuilder().withPattern(patternLayout).build();
                }
            }

            // Finally, use DynamicLayout if no layout is found
            return layout == null ? new DynamicLayout(loggerContext) : layout;
        }

        Filter getFilter(ConfigurableApplicationContext context) {
            String filterBeanName = this.kafkaAppenderProperties.getFilter();
            if (hasText(filterBeanName)) {
                return getBeanIfAvailable(context, filterBeanName, Filter.class);
            }
            return null;
        }

        private Property[] getProperties() {
            Map<String, String> kafkaProperties = this.kafkaAppenderProperties.getProperties();
            Property[] properties = new Property[kafkaProperties.size()];
            int i = 0;
            for (Map.Entry<String, String> entry : kafkaProperties.entrySet()) {
                properties[i++] = createProperty(entry.getKey(), entry.getValue());
            }
            return properties;
        }
    }
}