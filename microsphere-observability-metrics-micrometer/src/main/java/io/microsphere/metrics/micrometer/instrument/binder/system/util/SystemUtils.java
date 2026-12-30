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

package io.microsphere.metrics.micrometer.instrument.binder.system.util;

import io.microsphere.annotation.Nonnull;
import io.microsphere.logging.Logger;
import io.microsphere.metrics.micrometer.instrument.binder.system.constants.SystemConstants;
import io.microsphere.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

import static io.microsphere.io.IOUtils.readLines;
import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.metrics.micrometer.instrument.binder.system.constants.SystemConstants.CGROUP_DIRECTORY_PATH_PROPERTY_NAME;
import static io.microsphere.metrics.micrometer.instrument.binder.system.constants.SystemConstants.DEFAULT_CGROUP_DIRECTORY_PATH_PROPERTY_VALUE;
import static io.microsphere.metrics.micrometer.instrument.binder.system.constants.SystemConstants.DEFAULT_METRICS_COLLECTION_INTERVAL_PROPERTY_VALUE;
import static io.microsphere.metrics.micrometer.instrument.binder.system.constants.SystemConstants.DEFAULT_NETWORK_STATS_FILE_PATH;
import static io.microsphere.metrics.micrometer.instrument.binder.system.constants.SystemConstants.METRICS_COLLECTION_INTERVAL_PROPERTY_NAME;
import static io.microsphere.metrics.micrometer.instrument.binder.system.constants.SystemConstants.NETWORK_STATS_FILE_PATH_PROPERTY_NAME;
import static io.microsphere.util.StringUtils.EMPTY_STRING_ARRAY;
import static java.lang.Long.parseLong;
import static java.lang.System.getProperty;
import static java.nio.file.Files.newInputStream;

/**
 * The Utilities of System
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see SystemConstants
 * @since 1.0.0
 */
public abstract class SystemUtils {

    private static final Logger logger = getLogger(SystemUtils.class);

    /**
     * Get the CGroup Directory Path
     *
     * @return the CGroup Directory Path
     */
    @Nonnull
    public static String getCGroupDirectoryPath() {
        return getProperty(CGROUP_DIRECTORY_PATH_PROPERTY_NAME, DEFAULT_CGROUP_DIRECTORY_PATH_PROPERTY_VALUE);
    }

    /**
     * Get the Network Stats File Path
     *
     * @return the Network Stats File Path
     */
    @Nonnull
    public static String getNetworkStatsFilePath() {
        return getProperty(NETWORK_STATS_FILE_PATH_PROPERTY_NAME, DEFAULT_NETWORK_STATS_FILE_PATH);
    }

    /**
     * Get the Metrics Collection Interval (unit: millisecond)
     *
     * @return the Metrics Collection Interval (unit: millisecond)
     */
    public static long getMetricsCollectionInterval() {
        return parseLong(getProperty(METRICS_COLLECTION_INTERVAL_PROPERTY_NAME, DEFAULT_METRICS_COLLECTION_INTERVAL_PROPERTY_VALUE));
    }

    /**
     * Read the lines of file
     *
     * @param filePath the specified file path
     * @return the String array of lines; if the file can't be read, returns an empty String array {@link StringUtils#EMPTY_STRING_ARRAY}
     */
    @Nonnull
    public static String[] readLines(Path filePath) {
        try (InputStream inputStream = newInputStream(filePath)) {
            return readLines(inputStream);
        } catch (IOException e) {
            logger.error("The file[path: '{}'] can't be read", filePath, e);
        }
        return EMPTY_STRING_ARRAY;
    }

    private SystemUtils() {
    }
}
