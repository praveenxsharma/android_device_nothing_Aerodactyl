/*
 * Copyright (C) 2024-2025 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.nothing;

import android.os.Build;
import android.os.SystemProperties;
import android.util.Log;

import java.math.BigInteger;
import java.util.regex.Pattern;

public class NtFeaturesUtils {
    private static final Pattern HEX = Pattern.compile("(?:0[xX])?([0-9a-fA-F]+)[lL]?");
    private static final BigInteger sFeatures = loadFeatures();

    private static BigInteger loadFeatures() {
        try {
            BigInteger base = parse(SystemProperties.get("ro.build.nothing.feature.base", "0"));
            BigInteger product = parse(SystemProperties.get(
                    "ro.build.nothing.feature.diff.product." + Build.PRODUCT, "0"));
            BigInteger device = parse(SystemProperties.get(
                    "ro.build.nothing.feature.diff.device." + Build.DEVICE, "0"));
            // Device and product masks toggle, rather than add, the corresponding bits.
            return base.xor(product).xor(device);
        } catch (IllegalArgumentException e) {
            // A corrupt property must not crash every class loader using this library,
            // or accidentally enable features solely from a remaining difference mask.
            Log.w("NtFeaturesUtils", "Invalid Nothing feature mask; disabling optional features");
            return BigInteger.ZERO;
        }
    }

    private static BigInteger parse(String value) {
        var matcher = HEX.matcher(value);
        if (!matcher.matches()) throw new IllegalArgumentException("Invalid feature mask");
        return new BigInteger(matcher.group(1), 16);
    }

    public static boolean isSupport(int... features) {
        if (features == null) return false;
        for (int feature : features) {
            if (feature < 0 || feature >= sFeatures.bitLength() || !sFeatures.testBit(feature)) {
                return false;
            }
        }
        return true;
    }
}
