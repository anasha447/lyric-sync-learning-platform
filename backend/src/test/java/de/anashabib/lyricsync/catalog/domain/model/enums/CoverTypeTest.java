package de.anashabib.lyricsync.catalog.domain.model.enums;

import de.anashabib.lyricsync.catalog.domain.model.CoverKey;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CoverTypeTest {

    @Test
    void knowsAPictureByItsBytes() {
        assertThat(CoverType.of(bytes("\u00ff\u00d8\u00ff\u00e0 jpeg"))).contains(CoverType.JPEG);
        assertThat(CoverType.of(bytes("\u0089PNG\r\n\u001a\n png"))).contains(CoverType.PNG);
        assertThat(CoverType.of(bytes("RIFF1234WEBPVP8 "))).contains(CoverType.WEBP);
    }

    @Test
    void refusesEverythingElse() {
        assertThat(CoverType.of(bytes(""))).isEmpty();
        assertThat(CoverType.of(bytes("<svg onload='alert(1)'></svg>"))).isEmpty();
        assertThat(CoverType.of(bytes("RIFF1234WAVEfmt "))).as("a sound file starts like a WebP").isEmpty();
    }

    @Test
    void theKeyIsTheHashOfTheContent() {
        CoverKey key = CoverKey.of(bytes("same"), CoverType.WEBP);

        assertThat(key.value()).matches("cover/[0-9a-f]{64}\\.webp").isEqualTo(CoverKey.of(bytes("same"), CoverType.WEBP).value());
        assertThat(key.contentType()).isEqualTo("image/webp");
        assertThatThrownBy(() -> new CoverKey("cover/../secret.png")).isInstanceOf(IllegalArgumentException.class);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }
}
