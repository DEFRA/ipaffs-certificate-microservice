package uk.gov.defra.tracesx.certificate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.defra.tracesx.certificate.model.Certificate;
import uk.gov.defra.tracesx.certificate.utils.CertificatePdfGenerator;
import uk.gov.defra.tracesx.certificate.utils.ReferenceNumberGenerator;

@ExtendWith(MockitoExtension.class)
class CertificateServiceTest {

  @Mock
  private CertificatePdfGenerator pdfGenerator;

  @Test
  void shouldCreateCertificateWithHtmlContent() {
    var reference = ReferenceNumberGenerator.valueOf("CHEDP.GB.2018.1234567");
    var certificateService = new CertificateService(pdfGenerator);
    String html = "<html lang='en'>cert content</html>";
    byte[] pdfBytes = {1, 2, 3};
    when(pdfGenerator.createPdf(html)).thenReturn(pdfBytes);

    Certificate pdf = certificateService.getPdf(reference, html);

    assertThat(pdf.getReferenceNumber()).isEqualTo(reference);
    assertThat(pdf.getDocument()).isEqualTo(pdfBytes);
  }
}
