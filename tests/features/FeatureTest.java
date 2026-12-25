// SPDX-License-Identifier: Apache-2.0
import android.os.Build;
import android.os.SystemProperties;
import com.nothing.NtFeaturesUtils;
import java.io.FileReader;
import java.math.BigInteger;

public class FeatureTest {
    private static final String PREFIX = "ro.build.nothing.feature.";
    private static BigInteger expected(String key) {
        String value = SystemProperties.props.getProperty(PREFIX + key, "0");
        return new BigInteger(value.replaceFirst("^0[xX]", "").replaceFirst("[lL]$", ""), 16);
    }
    public static void main(String[] args) throws Exception {
        Build.PRODUCT = args[1];
        Build.DEVICE = args[2];
        try (FileReader input = new FileReader(args[0])) {
            SystemProperties.props.load(input);
        }
        boolean bad = args.length == 4;
        if (bad) SystemProperties.props.setProperty(PREFIX + "base", args[3]);
        BigInteger mask = bad ? BigInteger.ZERO
                : expected("base").xor(expected("diff.product." + Build.PRODUCT)).xor(expected("diff.device." + Build.DEVICE));
        for (int bit=0; bit<512; bit++) {
            if (NtFeaturesUtils.isSupport(bit) != mask.testBit(bit)) throw new AssertionError("Incorrect bit " + bit);
            if (NtFeaturesUtils.isSupport(bit, bit+1) != (mask.testBit(bit) && mask.testBit(bit+1))) {
                throw new AssertionError("Incorrect conjunction " + bit);
            }
        }
        if (NtFeaturesUtils.isSupport(-1) || NtFeaturesUtils.isSupport(Integer.MAX_VALUE)
                || NtFeaturesUtils.isSupport((int[]) null) || !NtFeaturesUtils.isSupport()) throw new AssertionError("Bounds");
        System.out.println("PASS: " + Build.PRODUCT + " " + Build.DEVICE + (bad ? " malformed mask" : " stock mask"));
    }
}
