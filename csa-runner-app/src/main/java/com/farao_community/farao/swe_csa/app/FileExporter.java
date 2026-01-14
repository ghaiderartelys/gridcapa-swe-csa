package com.farao_community.farao.swe_csa.app;

import com.farao_community.farao.swe_csa.app.s3.S3ArtifactsAdapter;
import com.farao_community.farao.swe_csa.app.utils.TmpFile;
import com.powsybl.iidm.network.Network;
import com.powsybl.openrao.data.crac.api.Crac;
import com.powsybl.openrao.data.raoresult.api.RaoResult;
import com.powsybl.openrao.raoapi.json.JsonRaoParameters;
import com.powsybl.openrao.raoapi.parameters.RaoParameters;
import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import org.springframework.stereotype.Service;

@Service
public class FileExporter {

    private static final String IIDM_EXPORT_FORMAT = "XIIDM";
    private static final String IIDM_EXTENSION = "xiidm";

    private static final DateTimeFormatter HOURLY_NAME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'_'HHmm").withZone(
        ZoneId.of("UTC"));

    private final S3ArtifactsAdapter s3ArtifactsAdapter;

    public FileExporter(S3ArtifactsAdapter s3ArtifactsAdapter) {
        this.s3ArtifactsAdapter = s3ArtifactsAdapter;
    }

    @WithSpan("saveNetworkInArtifact")
    public String saveNetworkInArtifact(@SpanAttribute("taskId") String taskId, Network network, @SpanAttribute("networkFilePath") String networkFilePath) {
        try (var tmp = new NemoTmpFile()) {
            network.write(IIDM_EXPORT_FORMAT, new Properties(), tmp.getTempFile().toPath());
            s3ArtifactsAdapter.uploadFile(networkFilePath, tmp);
            return s3ArtifactsAdapter.generatePreSignedUrl(networkFilePath);
        } catch (IOException e) {
            throw new RuntimeException("Error uploading network", e);
        }
    }

    public static class NemoTmpFile extends TmpFile {

        public NemoTmpFile() throws IOException {
            super();
            // we just want the file name, but the file must not exist
            getTempFile().delete();
        }

        @Override
        public String getFileExtension() {
            return ".xiidm";
        }
    }

    @WithSpan("saveRaoResultInArtifact")
    public void saveRaoResultInArtifact(@SpanAttribute("destinationPath") String destinationPath, RaoResult raoResult, Crac crac) {
        try (var tmp = new TmpFile()) {
            Properties propertiesAmperes = new Properties();
            propertiesAmperes.setProperty("rao-result.export.json.flows-in-amperes", "true");
            raoResult.write("JSON", crac, propertiesAmperes, tmp.writeStream());
            s3ArtifactsAdapter.uploadFile(destinationPath, tmp);
        } catch (IOException e) {
            throw new RuntimeException("Error uploading Rao results", e);
        }
    }

    @WithSpan("uploadRaoParameters")
    public String uploadRaoParameters(@SpanAttribute("instant") Instant utcInstant) {
        String raoParametersFilePath = String.format("configurations/rao-parameters-%s", HOURLY_NAME_FORMATTER.format(utcInstant).concat(".json"));
        RaoParameters raoParameters = RaoParameters.load();
        try (var tmp = new TmpFile()) {
            JsonRaoParameters.write(raoParameters, tmp.writeStream());
            s3ArtifactsAdapter.uploadFile(raoParametersFilePath, tmp);
            return s3ArtifactsAdapter.generatePreSignedUrl(raoParametersFilePath);
        } catch (IOException e) {
            throw new RuntimeException("Error uploading Rao parameters", e);
        }
    }

}
