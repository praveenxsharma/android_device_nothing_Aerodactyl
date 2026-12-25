// SPDX-License-Identifier: Apache-2.0
package android.os;
import java.util.Properties;
public class SystemProperties {
    public static Properties props = new Properties();
    public static String get(String key, String fallback) { return props.getProperty(key, fallback); }
}
