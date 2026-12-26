package org.example.ui;

import org.example.model.ScanReport;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class AuthZScanner extends JFrame {
    private final JTextField filePathField;
    private final JButton browseButton;
    private final JButton scanButton;
    private final JTextArea outputArea;
    private final JButton exportButton;

    private ScanReport latestReport;
    private File seclectedFile;

    public AuthZScanner(){
        setTitle("AuthZ Scanner: Authorization(BFLA and BOLA)  security Scanner" );
        setSize(750,500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10,10));

        JLabel titleLabel= new JLabel("AuthZ Scanner- spring Boot Security Scanner");
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial",Font.BOLD,20));

        add(titleLabel,BorderLayout.NORTH);
        JPanel inputPanel=new JPanel(new BorderLayout(10,10));
        filePathField=new JTextField();
        filePathField.setEditable(false);
        browseButton=new JButton("Browse ZIP");

        inputPanel.add(filePathField,BorderLayout.CENTER);
        inputPanel.add(browseButton,BorderLayout.EAST);

        outputArea=new JTextArea();
        outputArea.setEditable(false);

        outputArea.setFont(new Font("Monospaced", Font.PLAIN,13));
        JScrollPane scrollPane=new JScrollPane(outputArea);

        scanButton=new JButton("Start Scan");
        exportButton=new JButton("Export JSON Report");

        exportButton.setEnabled(false);

        JPanel centerPanel=new JPanel(new BorderLayout(10,10));
        centerPanel.add(inputPanel,BorderLayout.NORTH);
        centerPanel.add(scrollPane,BorderLayout.CENTER);

        add(centerPanel,BorderLayout.CENTER);

        JPanel buttonPanel=new JPanel();

        buttonPanel.add(scanButton);
        buttonPanel.add(exportButton);

        add(buttonPanel,BorderLayout.SOUTH);
        exportButton.addActionListener(e->exportReport());

        browseButton.addActionListener(e->selectZipFile());

        scanButton.addActionListener(e->startScan());

    }
}
