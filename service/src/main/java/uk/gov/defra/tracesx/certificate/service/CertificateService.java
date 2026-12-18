package uk.gov.defra.tracesx.certificate.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import uk.gov.defra.tracesx.certificate.model.Certificate;
import uk.gov.defra.tracesx.certificate.utils.CertificatePdfGenerator;
import uk.gov.defra.tracesx.certificate.utils.ReferenceNumberGenerator;

@Service
public class CertificateService {

  private final CertificatePdfGenerator pdfGenerator;

  @Autowired
  public CertificateService(CertificatePdfGenerator pdfGenerator) {
    this.pdfGenerator = pdfGenerator;
  }

  public Certificate getPdf(ReferenceNumberGenerator reference, String htmlContent) {
    return new Certificate(reference, pdfGenerator.createPdf(htmlContent));
  }
}
