package com.farao_community.farao.swe_csa.app;

import com.farao_community.farao.swe_csa.api.exception.CsaInvalidDataException;
import com.farao_community.farao.swe_csa.app.s3.S3ArtifactsAdapter;
import com.farao_community.farao.swe_csa.app.shift.SweCsaZonalData;
import com.powsybl.glsk.api.GlskDocument;
import com.powsybl.glsk.api.io.GlskDocumentImporter;
import com.powsybl.glsk.api.io.GlskDocumentImporters;
import com.powsybl.glsk.commons.ZonalData;
import com.powsybl.iidm.modification.scalable.Scalable;
import com.powsybl.iidm.network.Network;
import com.powsybl.openrao.commons.OpenRaoException;
import com.powsybl.openrao.data.crac.api.Crac;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.Instant;
import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

@Service
public class FileImporter {
    private final Logger businessLogger;

    public FileImporter(Logger businessLogger, S3ArtifactsAdapter s3ArtifactsAdapter) {
        this.businessLogger = businessLogger;
    }

    @WithSpan("importCrac")
    public Crac importCrac(String taskId, String cracFileUrl, Network network) {
        try (var is = openUrlStream(taskId, cracFileUrl)) {
            return Crac.read(getFileNameFromUrl(taskId, cracFileUrl), is, network);
        } catch (OpenRaoException | CsaInvalidDataException | IOException e) {
            String message = String.format("Exception occurred while importing CRAC file %s", getFileNameFromUrl(taskId, cracFileUrl));
            throw new CsaInvalidDataException(taskId, message, e);
        }
    }

    @WithSpan("importNetwork")
    public Network importNetwork(String taskId, String networkFileUrl) {
        try (var is = openUrlStream(taskId, networkFileUrl)) {
            return Network.read(getFileNameFromUrl(taskId, networkFileUrl), is);
        } catch (Exception e) {
            String message = String.format("Exception occurred while importing network %s", getFileNameFromUrl(taskId, networkFileUrl));
            throw new CsaInvalidDataException(taskId, message, e);
        }
    }

    private InputStream openUrlStream(String taskId, String urlString) {
        try {
            URL url = new URI(urlString).toURL();
            return url.openStream(); // NOSONAR
        } catch (IOException | URISyntaxException | IllegalArgumentException e) {
            throw new CsaInvalidDataException(taskId, String.format("Exception occurred while retrieving file content from : %s", urlString), e);
        }
    }

    private String getFileNameFromUrl(String taskId, String stringUrl) {
        try {
            URL url = new URI(stringUrl).toURL();
            return FilenameUtils.getName(url.getPath());
        } catch (IOException | URISyntaxException | IllegalArgumentException e) {
            throw new CsaInvalidDataException(taskId, String.format("Exception occurred while retrieving file name from : %s", stringUrl), e);
        }
    }

    @WithSpan("getZonalData")
    public ZonalData<Scalable> getZonalData(String taskId, Instant instant, String glskUri, Network network) {
        try (var is1 = openUrlStream(taskId, glskUri)) {
            GlskDocumentImporter glskDocumentImporter = GlskDocumentImporters.findImporter(is1);
            try (var is2 = openUrlStream(taskId, glskUri)) {
                GlskDocument glskDocument = glskDocumentImporter.importGlsk(is2);
                businessLogger.info("Glsk document imported");
                return glskDocument.getZonalScalable(network, instant);
            }
        } catch (Exception e) {
            businessLogger.error("Glsk document couldn't be imported, as a backup solution Scalable proportional to network generators will be used");
            return SweCsaZonalData.getZonalData(network);
        }
    }
}
