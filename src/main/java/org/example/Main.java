package org.example;

import org.example.ui.AuthZScanner;

import javax.swing.*;


public final class Main {
    private Main(){}

    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            AuthZScanner ui=new AuthZScanner();
            ui.setVisible(true);
        });
    }

}