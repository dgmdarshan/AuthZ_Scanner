package org.example.ui;

import org.example.analyzer.AuthorizationAnalyzer;
import org.example.analyzer.SecurityConfigAnalyzer;
import org.example.core.VulnerabilityEngine;
import org.example.discovery.JavaFileDiscovery;
import org.example.extractor.ZipExtractor;
import org.example.model.*;
import org.example.parser.ControllerParser;
import org.example.parser.EndpointExtractor;
import org.example.report.JsonReportGenerator;
import org.example.report.ScanReportBuilder;

import javax.swing.*;

import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

public class AuthZScanner extends JFrame {
    private final JTextField filePathField;
    private final JButton browseButton;
    private final JButton scanButton;
    private final JTextArea outputArea;
    private final JButton exportButton;

    private ScanReport latestReport;

    private File selectedFile;

    public AuthZScanner() {

        setTitle("AuthZ Guard - Authorization Security Scanner");

        setSize(750, 500);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setLocationRelativeTo(null);

        setLayout(new BorderLayout(10, 10));

        JLabel titleLabel =
                new JLabel("AuthZ Guard - Spring Boot Security Scanner");

        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));

        add(titleLabel, BorderLayout.NORTH);

        JPanel inputPanel = new JPanel(new BorderLayout(10, 10));

        filePathField = new JTextField();

        filePathField.setEditable(false);

        browseButton = new JButton("Browse ZIP");

        inputPanel.add(filePathField, BorderLayout.CENTER);

        inputPanel.add(browseButton, BorderLayout.EAST);

        outputArea = new JTextArea();

        outputArea.setEditable(false);

        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 13));

        JScrollPane scrollPane = new JScrollPane(outputArea);

        scanButton = new JButton("Start Scan");
        exportButton = new JButton("Export JSON Report");

        exportButton.setEnabled(false);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));

        centerPanel.add(inputPanel, BorderLayout.NORTH);

        centerPanel.add(scrollPane, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel();

        buttonPanel.add(scanButton);
        buttonPanel.add(exportButton);

        add(buttonPanel, BorderLayout.SOUTH);
        exportButton.addActionListener(
                e -> exportReport()
        );

        browseButton.addActionListener(e -> selectZipFile());

        scanButton.addActionListener(e -> startScan());
    }

    private void exportReport() {

        if (latestReport == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please complete a scan before exporting."
            );

            return;
        }

        JFileChooser chooser = new JFileChooser();

        chooser.setDialogTitle(
                "Save AuthZ Guard JSON Report"
        );

        chooser.setSelectedFile(
                new File("authzguard-report.json")
        );

        chooser.setFileFilter(
                new javax.swing.filechooser.FileNameExtensionFilter(
                        "JSON Files (*.json)",
                        "json"
                )
        );

        int choice = chooser.showSaveDialog(this);

        if (choice != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path outputPath =
                chooser.getSelectedFile().toPath();

        if (!outputPath.getFileName()
                .toString()
                .toLowerCase(java.util.Locale.ROOT)
                .endsWith(".json")) {

            outputPath = outputPath.resolveSibling(
                    outputPath.getFileName() + ".json"
            );
        }

        final Path finalOutputPath = outputPath;

        exportButton.setEnabled(false);

        SwingWorker<Void, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected Void doInBackground()
                            throws Exception {

                        new JsonReportGenerator().generate(
                                latestReport,
                                finalOutputPath
                        );

                        return null;
                    }

                    @Override
                    protected void done() {

                        try {

                            get();

                            outputArea.append(
                                    "\nJSON report exported successfully.\n"
                            );

                            outputArea.append(
                                    "Saved to: "
                                            + finalOutputPath
                                            + "\n"
                            );

                            JOptionPane.showMessageDialog(
                                    AuthZScanner.this,
                                    "Report exported successfully!"
                            );

                        } catch (Exception exception) {

                            Throwable cause =
                                    exception.getCause() != null
                                            ? exception.getCause()
                                            : exception;

                            JOptionPane.showMessageDialog(
                                    AuthZScanner.this,
                                    "Export failed: "
                                            + cause.getMessage(),
                                    "Export Error",
                                    JOptionPane.ERROR_MESSAGE
                            );

                        } finally {

                            exportButton.setEnabled(true);
                        }
                    }
                };

        worker.execute();
    }
    private void selectZipFile() {

        JFileChooser chooser = new JFileChooser();

        chooser.setDialogTitle("Select Spring Boot Project ZIP");

        chooser.setFileFilter(
                new javax.swing.filechooser.FileNameExtensionFilter(
                        "ZIP Files (*.zip)", "zip"
                )
        );

        int result = chooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {

            File candidate = chooser.getSelectedFile();

            if (!candidate.isFile() || !candidate.canRead()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Please select a readable ZIP file.",
                        "Invalid File",
                        JOptionPane.ERROR_MESSAGE
                );

                return;
            }

            if (!candidate.getName()
                    .toLowerCase(java.util.Locale.ROOT)
                    .endsWith(".zip")) {

                JOptionPane.showMessageDialog(
                        this,
                        "Only ZIP files are supported.",
                        "Invalid File",
                        JOptionPane.ERROR_MESSAGE
                );

                return;
            }

            selectedFile = candidate;

            filePathField.setText(selectedFile.getAbsolutePath());

            outputArea.append(
                    "Selected ZIP: " + selectedFile.getName() + "\n"
            );
        }
    }



    private void startScan() {

        if (selectedFile == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a ZIP file first."
            );

            return;
        }

        final Path zipToScan = selectedFile.toPath();

        scanButton.setEnabled(false);
        browseButton.setEnabled(false);

        outputArea.setText("");

        outputArea.append(
                "========== AUTHZ GUARD ==========\n"
        );

        outputArea.append(
                "Selected Project: "
                        + zipToScan.getFileName()
                        + "\n"
        );

        outputArea.append(
                "\nStarting security scan...\n"
        );

        SwingWorker<ScanResult, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected ScanResult doInBackground()
                            throws Exception {

                        Path extractionDirectory = null;

                        try {

                            ZipExtractor.ExtractionResult extraction =
                                    ZipExtractor.extract(zipToScan);

                            extractionDirectory =
                                    extraction.directory();


//                            List<Path> javaFiles=JavaFileDiscovery.discover(extractionDirectory);


                            List<Path> javaFiles =
                                    JavaFileDiscovery.discover(
                                            extractionDirectory
                                    );
                            List<ControllerInfo> controllers =
                                    ControllerParser.parse(javaFiles);
                            List<EndpointInfo> endpoints =
                                    EndpointExtractor.extract(controllers);


                            SecurityConfigAnalyzer.SecurityConfigResult securityConfig =
                                    SecurityConfigAnalyzer.analyze(javaFiles);

                            List<AuthorizationResult> authorizationResults =
                                    AuthorizationAnalyzer.analyze(
                                            endpoints,
                                            securityConfig
                                    );
                            List<Vulnerability> vulnerabilities =
                                    VulnerabilityEngine.analyze(
                                            authorizationResults
                                    );
                            List<String> relativeFiles =
                                    javaFiles.stream()
                                            .map(path ->
                                                    extraction.directory()
                                                            .relativize(path)
                                                            .toString()
                                            )
                                            .toList();

                            return new ScanResult(
                                    extraction.entryCount(),
                                    extraction.totalBytes(),
                                    relativeFiles,
                                    controllers,
                                    endpoints,
                                    authorizationResults,
                                    securityConfig,
                                    vulnerabilities
                            );

                        } finally {

                            if (extractionDirectory != null) {

                                ZipExtractor.deleteDirectory(
                                        extractionDirectory
                                );
                            }
                        }
                    }

                    @Override
                    protected void done() {

                        try {

                            ScanResult result = get();

                            outputArea.append(
                                    "\n[PHASE 2] ZIP Extraction\n"
                            );

                            outputArea.append(
                                    "Status: SUCCESS\n"
                            );

                            outputArea.append(
                                    "Archive entries: "
                                            + result.entryCount()
                                            + "\n"
                            );

                            outputArea.append(
                                    "Extracted bytes: "
                                            + result.totalBytes()
                                            + "\n"
                            );

                            outputArea.append(
                                    "\n[PHASE 3] Java File Discovery\n"
                            );

                            outputArea.append(
                                    "Status: SUCCESS\n"
                            );

                            outputArea.append(
                                    "Java files discovered: "
                                            + result.javaFiles().size()
                                            + "\n\n"
                            );

                            for (String file : result.javaFiles()) {

                                outputArea.append(
                                        "[JAVA] " + file + "\n"
                                );
                            }

                            outputArea.append(
                                    "\nPhase 3 completed successfully.\n"
                            );

                            outputArea.append(
                                    "Ready for controller parsing.\n"
                            );
                            outputArea.append(
                                    "\n[PHASE 4] SPRING CONTROLLER DETECTION\n"
                            );
                            outputArea.append(
                                    "Status: SUCCESS\n"
                            );

                            outputArea.append(
                                    "Controllers detected: "
                                            + result.controllers().size()
                                            + "\n"
                            );

                            for (ControllerInfo controller : result.controllers()) {

                                outputArea.append(
                                        "\n----------------------------------\n"
                                );

                                outputArea.append(
                                        "Controller: "
                                                + controller.className()
                                                + "\n"
                                );


                                outputArea.append(
                                        "Package: "
                                                + controller.pacakgeName()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Type: "
                                                + controller.controllerType()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Base Path: "
                                                + controller.basePath()
                                                + "\n"
                                );

                                outputArea.append(

                                        "Source: "

                                                + controller.sourceFile().getFileName()

                                                + "\n"

                                );

                            }



                            outputArea.append(

                                    "\nPhase 4 completed successfully.\n"

                            );



                            outputArea.append(

                                    "\n[PHASE 5] REST API ENDPOINT EXTRACTION\n"

                            );



                            outputArea.append(

                                    "Status: SUCCESS\n"

                            );



                            outputArea.append(

                                    "Total Endpoints Detected: "

                                            + result.endpoints().size()

                                            + "\n"

                            );



                            for (EndpointInfo endpoint : result.endpoints()) {



                                outputArea.append(

                                        "\n----------------------------------\n"

                                );



                                outputArea.append(

                                        "Controller: "

                                                + endpoint.controllerName()

                                                + "\n"

                                );



                                outputArea.append(

                                        "Java Method: "

                                                + endpoint.javaMethodName()

                                                + "\n"

                                );



                                outputArea.append(

                                        "HTTP Method: "

                                                + endpoint.httpMethod()

                                                + "\n"

                                );



                                outputArea.append(

                                        "Endpoint: "

                                                + endpoint.endpointPath()

                                                + "\n"

                                );



                                outputArea.append(

                                        "Authorization Annotations: "

                                                + (

                                                endpoint.authorizationAnnotations().isEmpty()

                                                        ? "NONE DETECTED"

                                                        : String.join(

                                                        ", ",

                                                        endpoint.authorizationAnnotations()

                                                )

                                        )

                                                + "\n"

                                );



                                outputArea.append(

                                        "Source: "

                                                + endpoint.sourceFile()

                                                + "\n"

                                );

                            }



                            outputArea.append(

                                    "\nPhase 5 completed successfully.\n"

                            );

                            outputArea.append(

                                    "\n[PHASE 6] AUTHORIZATION ANALYSIS\n"

                            );



                            outputArea.append(

                                    "Security Configuration Found: "

                                            + result.securityConfig().configurationFound()

                                            + "\n"

                            );



                            outputArea.append(

                                    "Security Methods: "

                                            + result.securityConfig().securityMethods()

                                            + "\n"

                            );



                            for (AuthorizationResult auth :

                                    result.authorizationResults()) {



                                outputArea.append(

                                        "\n----------------------------------\n"

                                );



                                outputArea.append(

                                        "Endpoint: "

                                                + auth.httpMethod()

                                                + " "

                                                + auth.endpointPath()

                                                + "\n"

                                );



                                outputArea.append(

                                        "Controller: "

                                                + auth.controllerName()

                                                + "\n"

                                );



                                outputArea.append(

                                        "Authorization Status: "

                                                + auth.authorizationStatus()

                                                + "\n"

                                );



                                outputArea.append(

                                        "Evidence: "

                                                + auth.evidence()

                                                + "\n"

                                );



                                outputArea.append(

                                        "Description: "

                                                + auth.description()

                                                + "\n"

                                );

                            }



                            outputArea.append(

                                    "\nPhase 6 completed successfully.\n"

                            );

                            outputArea.append(

                                    "\n[PHASE 7] AUTHORIZATION SECURITY FINDINGS\n"

                            );



                            outputArea.append(

                                    "Total Review Findings: "

                                            + result.vulnerabilities().size()

                                            + "\n"

                            );
                            for (Vulnerability vulnerability :
                                    result.vulnerabilities()) {

                                outputArea.append(
                                        "\n----------------------------------\n"
                                );

                                outputArea.append(
                                        "Finding: "
                                                + vulnerability.vulnerabilityName()
                                                + "\n"
                                );

                                outputArea.append(
                                        "CWE ID: "
                                                + vulnerability.cweId()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Severity: "
                                                + vulnerability.severity()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Confidence: "
                                                + vulnerability.confidence()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Endpoint: "
                                                + vulnerability.httpMethod()
                                                + " "
                                                + vulnerability.endpoint()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Controller: "
                                                + vulnerability.controller()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Evidence: "
                                                + vulnerability.evidence()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Description: "
                                                + vulnerability.descritpion()
                                                + "\n"
                                );

                                outputArea.append(
                                        "Mitigation: "
                                                + vulnerability.mitigation()
                                                + "\n"
                                );
                            }

                            outputArea.append(
                                    "\nPhase 7 completed successfully.\n"
                            );

                            latestReport = ScanReportBuilder.build(
                                    selectedFile.getName(),
                                    result.javaFiles().size(),
                                    result.controllers().size(),
                                    result.endpoints(),
                                    result.authorizationResults(),
                                    result.vulnerabilities()
                            );

                            exportButton.setEnabled(true);

                            outputArea.append(
                                    "\n[PHASE 8] REPORT GENERATION\n"
                            );

                            outputArea.append(
                                    "JSON report ready for export.\n"
                            );

                            outputArea.append(
                                    "Click 'Export JSON Report' to save.\n"
                            );
                        } catch (Exception exception) {

                            Throwable cause =
                                    exception.getCause() != null
                                            ? exception.getCause()
                                            : exception;

                            outputArea.append(
                                    "\nScan failed: "
                                            + cause.getMessage()
                                            + "\n"
                            );

                        } finally {

                            scanButton.setEnabled(true);
                            browseButton.setEnabled(true);
                        }
                    }
                };

        worker.execute();
    }
}