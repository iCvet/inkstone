package com.inkstone.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.dict.ProductCategory;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 石种按类目可选（database.md 5.3）。 */
class StoneTypeTest {

    @Test
    @DisplayName("砚台可选 DUAN、SHE、TAO、CHENGNI、OTHER")
    void inkstone() {
        assertThat(allowedFor(ProductCategory.INKSTONE))
                .containsExactly(StoneType.DUAN, StoneType.SHE, StoneType.TAO, StoneType.CHENGNI, StoneType.OTHER);
    }

    @Test
    @DisplayName("石茶盘可选 WUJIN、DUAN、SHE、OTHER")
    void teaTray() {
        assertThat(allowedFor(ProductCategory.TEA_TRAY))
                .containsExactlyInAnyOrder(StoneType.WUJIN, StoneType.DUAN, StoneType.SHE, StoneType.OTHER);
    }

    @Test
    @DisplayName("案头摆件不用石种")
    void ornament() {
        assertThat(allowedFor(ProductCategory.ORNAMENT)).isEmpty();
    }

    private static StoneType[] allowedFor(ProductCategory category) {
        return Arrays.stream(StoneType.values())
                .filter(t -> t.isAllowedFor(category))
                .toArray(StoneType[]::new);
    }
}
