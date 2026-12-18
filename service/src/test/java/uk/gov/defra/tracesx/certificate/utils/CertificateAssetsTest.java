package uk.gov.defra.tracesx.certificate.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CertificateAssetsTest {

  private final CertificateAssets assets = new CertificateAssets();

  @Test
  void resolvesVersionedStylesheetAndAlreadyResolvedUri() throws IOException {
    String css = "/public/stylesheets/certificate.css";
    String uri = assets.resolveURI(null, css + "?v=1.0.0");
    assertThat(uri).isNotNull().isEqualTo(assets.resolveURI(null, css));
    assertThat(assets.resolveURI(null, uri)).isEqualTo(uri);
    try (var reader = assets.getUrl(uri).getReader()) {
      assertThat(reader.read()).isNotEqualTo(-1);
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "icon-check", "defra_logo", "statuses/amend", "statuses/cancelled", "statuses/draft",
      "statuses/in_progress", "statuses/modify", "statuses/new", "statuses/partially_rejected",
      "statuses/rejected", "statuses/replaced", "statuses/split_consignment", "statuses/submitted",
      "statuses/validated"
  })
  void resolvesPackagedImages(String image) throws IOException {
    String uri = assets.resolveURI(null, "/public/images/" + image + ".png");
    try (var in = assets.getUrl(uri).getStream()) {
      assertThat(ImageIO.read(in)).isNotNull();
    }
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {
      "", "/public/images/statuses/missing.png", "/public/../application.yml",
      "/public/images/statuses/../../draft.png", "asset:/public/%2e%2e/application.yml",
      "http://example.org/public/images/statuses/draft.png", "//example.org/style.css",
      "https://example.org/public/stylesheets/certificate.css", "file:///tmp/style.css",
      "data:image/png;base64,AAAA", "jar:file:/tmp/test.jar!/style.css"
  })
  void rejectsExternalAndUnknownResources(String uri) {
    assertThat(assets.resolveURI("http://example.org", uri)).isNull();
    assertThatThrownBy(() -> assets.getUrl(uri)).isInstanceOf(IllegalArgumentException.class);
  }
}
