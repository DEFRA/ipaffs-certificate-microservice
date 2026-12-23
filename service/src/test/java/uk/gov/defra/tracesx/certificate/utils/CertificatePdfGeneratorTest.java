package uk.gov.defra.tracesx.certificate.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.defra.tracesx.certificate.CertificateConfiguration;
import uk.gov.defra.tracesx.certificate.utils.exception.InvalidHtmlException;
import uk.gov.defra.tracesx.certificate.utils.exception.PdfGenerationException;

@ExtendWith(MockitoExtension.class)
class CertificatePdfGeneratorTest {

  private final CertificateConfiguration config = new CertificateConfiguration();
  private final CertificatePdfGenerator generator =
      new CertificatePdfGenerator(config.fontFile(), config.fontFileBold());

  @InjectMocks
  private CertificatePdfGenerator generatorWithInvalidFonts;
  @Mock
  private FontFile fontFile;

  @Test
  void shouldThrowExceptionIfFontFileIsMissing() {
    assertThatThrownBy(() -> new CertificatePdfGenerator(null, null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldGeneratePdf() throws IOException {
    byte[] bytes = generator.createPdf("<html lang=\"en\"><p>hello</p></html>");
    try (PDDocument document = PDDocument.load(bytes)) {
      assertThat(document.getDocumentCatalog().getLanguage()).isEqualTo(Locale.UK.getLanguage());
    }
  }

  @Test
  void shouldStyleBlankCertificateWithoutAddingWatermark() throws IOException {
    String html = """
        <html lang="en"><head><title>Blank certificate</title>
          <link href="/public/stylesheets/certificate.css" rel="stylesheet" />
        </head><body><div class="checkbox"></div></body></html>
        """;
    try (PDDocument document = PDDocument.load(generator.createPdf(Sanitizer.sanitize(html)))) {
      assertThat(new PDFTextStripper().getText(document)).contains("Page 1 of 1");
      assertThat(document.getPage(0).getResources().getXObjectNames()).isEmpty();
    }
  }

  @Test
  void shouldRenderWatermarkAndCheckboxFromVersionedStylesheet() throws IOException {
    String html = """
        <html lang="en"><head>
          <link href="/public/stylesheets/certificate.css?v=1.0.0" rel="stylesheet" />
        </head><body>
          <div class="certificate-watermark"><div class="wrapper">
            <img src="/public/images/statuses/draft.png" alt="Draft" />
          </div></div>
          <div class="checkbox checked"></div>
          <p>Certificate</p>
        </body></html>
        """;
    try (PDDocument document = PDDocument.load(generator.createPdf(Sanitizer.sanitize(html)))) {
      assertThat(new PDFTextStripper().getText(document)).contains("Page 1 of 1");
      var resources = document.getPage(0).getResources();
      Set<Integer> imageWidths = new HashSet<>();
      for (var name : resources.getXObjectNames()) {
        if (resources.getXObject(name) instanceof PDImageXObject image) {
          imageWidths.add(image.getWidth());
        }
      }
      // Source PNG widths for the draft watermark and the checkbox background.
      assertThat(imageWidths).contains(400, 240);
    }
  }

  @Test
  void shouldThrowInvalidHtmlException() {
    assertThatThrownBy(() -> generator.createPdf("<broken>content<///"))
        .isInstanceOf(InvalidHtmlException.class);
  }

  @Test
  void shouldThrowPdfGenerationException() {
    assertThatThrownBy(
        () -> generatorWithInvalidFonts.createPdf("<html lang=\"en\"><p>hello</p></html>"))
        .isInstanceOf(PdfGenerationException.class);
  }
}
