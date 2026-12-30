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
package io.microsphere.metrics.micrometer.instrument.binder;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.microsphere.logging.Logger;
import org.junit.jupiter.api.BeforeEach;

import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.reflect.ConstructorUtils.newInstance;
import static io.microsphere.reflect.JavaType.from;

/**
 * Abstract Metrics Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
public abstract class AbstractMetricsTest<T extends MeterBinder> {

    protected final Logger logger = getLogger(getClass());

    protected final MeterRegistry registry = createRegistry();

    protected final T metrics = createMetrics();

    protected MeterRegistry createRegistry() {
        return new SimpleMeterRegistry();
    }

    protected T createMetrics() {
        Class<?> metricsType = from(getClass())
                .as(AbstractMetricsTest.class)
                .getGenericType(0)
                .toClass();
        return (T) newInstance(metricsType);
    }

    @BeforeEach
    protected void bindTo() {
        metrics.bindTo(registry);
        logger.info("The Metrics[type:'{}'] bound to the registry[type:'{}']", metrics.getClass().getName(), registry.getClass().getName());
    }
}
